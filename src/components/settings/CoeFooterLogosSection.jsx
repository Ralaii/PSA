import { useRef, useState } from "react";
import { ImageIcon, Star, Trash2, Upload } from "lucide-react";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { Field } from "@/components/employeeEdit/FormField";
import ConfirmDialog from "@/components/ui/ConfirmDialog";
import { LogoListSkeleton } from "@/components/skeleton/settings/LogoListSkeleton";
import {
  useAddFooterLogo,
  useDeleteFooterLogo,
  useFooterLogos,
  useSetDefaultFooterLogo,
} from "@/hooks/useAppSettings";
import { errorMessage } from "@/utils/apiError";
import { SettingsSection } from "./SettingsUi";

const MAX_BYTES = 1024 * 1024;
const ACCEPT = "image/png,image/jpeg";

function AddLogoForm() {
  const add = useAddFooterLogo();
  const fileRef = useRef(null);
  const [name, setName] = useState("");
  const [file, setFile] = useState(null);
  const [preview, setPreview] = useState(null);
  const [makeDefault, setMakeDefault] = useState(false);
  const [error, setError] = useState(null);

  const pick = (f) => {
    setError(null);
    if (preview) URL.revokeObjectURL(preview);
    if (!f) return (setFile(null), setPreview(null));
    if (!["image/png", "image/jpeg"].includes(f.type)) return setError("Only PNG or JPEG images are allowed.");
    if (f.size > MAX_BYTES) return setError("The logo must be 1 MB or smaller.");
    setFile(f);
    setPreview(URL.createObjectURL(f));
    if (!name.trim()) setName(f.name.replace(/\.[^.]+$/, ""));
  };

  const reset = () => {
    if (preview) URL.revokeObjectURL(preview);
    setName(""); setFile(null); setPreview(null); setMakeDefault(false); setError(null);
    if (fileRef.current) fileRef.current.value = "";
  };

  const onSubmit = async (e) => {
    e.preventDefault();
    if (!name.trim()) return setError("Logo name is required.");
    if (!file) return setError("Choose an image file.");
    try {
      await add.mutateAsync({ name: name.trim(), file, makeDefault });
      reset();
    } catch {
      // the toast shows the server's message
    }
  };

  return (
    <form onSubmit={onSubmit} noValidate className="flex flex-wrap items-end gap-4 p-5">
      <div className="flex size-16 shrink-0 items-center justify-center overflow-hidden rounded-lg border border-dashed border-zinc-300 bg-white dark:border-zinc-700">
        {preview ? <img src={preview} alt="" className="max-h-full max-w-full object-contain" /> : <ImageIcon className="size-5 text-zinc-400" />}
      </div>
      <div className="min-w-48 flex-1">
        <Field label="Logo name" htmlFor="footerLogoName">
          <Input id="footerLogoName" value={name} maxLength={100} placeholder="ISO 9001 certified"
            onChange={(e) => setName(e.target.value)} />
        </Field>
      </div>
      <div className="min-w-48 flex-1">
        <Field label="Image (PNG or JPEG, up to 1 MB)" htmlFor="footerLogoFile">
          <Input id="footerLogoFile" ref={fileRef} type="file" accept={ACCEPT}
            onChange={(e) => pick(e.target.files?.[0] ?? null)} />
        </Field>
      </div>
      <label className="flex h-9 cursor-pointer items-center gap-2 text-sm">
        <input type="checkbox" checked={makeDefault} onChange={(e) => setMakeDefault(e.target.checked)} />
        Make default
      </label>
      <Button type="submit" disabled={add.isPending}>
        <Upload className="size-4" /> {add.isPending ? "Uploading…" : "Add logo"}
      </Button>
      {error && <p className="basis-full text-sm text-destructive">{error}</p>}
    </form>
  );
}

function CoeFooterLogosSection() {
  const { data: logos, isPending, isError, error, refetch } = useFooterLogos();
  const setDefault = useSetDefaultFooterLogo();
  const remove = useDeleteFooterLogo();
  const [toDelete, setToDelete] = useState(null);

  const confirmDelete = async () => {
    try {
      await remove.mutateAsync(toDelete.id);
      setToDelete(null);
    } catch {
      // the toast shows the server's message
    }
  };

  return (
    <SettingsSection
      icon={ImageIcon}
      title="Footer logos"
      description="Choices for the left logo in the COE footer; the right one is always the PSA QR logo. The default is preselected on the COE form."
    >
      <AddLogoForm />

      {isPending ? (
        <LogoListSkeleton />
      ) : isError ? (
        <div className="space-y-3 p-5">
          <p className="text-sm text-destructive">{errorMessage(error)}</p>
          <Button variant="outline" onClick={() => refetch()}>Try again</Button>
        </div>
      ) : logos.length === 0 ? (
        <p className="p-5 text-sm text-muted-foreground">
          No footer logos yet. Until you add one, the COE footer shows only the PSA QR logo.
        </p>
      ) : (
        <ul className="divide-y divide-zinc-200 dark:divide-zinc-800">
          {logos.map((logo) => (
            <li key={logo.id} className="flex items-center gap-4 px-5 py-3">
              <div className="flex h-12 w-20 shrink-0 items-center justify-center rounded border bg-white p-1">
                <img src={logo.image} alt="" className="max-h-full max-w-full object-contain" />
              </div>
              <div className="min-w-0 flex-1">
                <p className="truncate font-medium">{logo.name}</p>
                {logo.isDefault && (
                  <p className="text-xs text-blue-600 dark:text-blue-400">Default</p>
                )}
              </div>
              {!logo.isDefault && (
                <Button variant="outline" size="sm" disabled={setDefault.isPending}
                  onClick={() => setDefault.mutate(logo.id)}>
                  <Star className="size-4" /> Make default
                </Button>
              )}
              <Button variant="ghost" size="sm" aria-label={`Delete ${logo.name}`}
                onClick={() => setToDelete(logo)}>
                <Trash2 className="size-4" />
              </Button>
            </li>
          ))}
        </ul>
      )}

      <ConfirmDialog
        open={Boolean(toDelete)}
        onOpenChange={(open) => !open && setToDelete(null)}
        title="Delete footer logo?"
        description={toDelete ? `"${toDelete.name}" will be removed from the choices. COEs already issued are not affected.` : ""}
        confirmLabel="Delete"
        destructive
        loading={remove.isPending}
        onConfirm={confirmDelete}
      />
    </SettingsSection>
  );
}

export default CoeFooterLogosSection;

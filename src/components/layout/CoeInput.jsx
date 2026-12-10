import { Controller, useForm, useWatch } from "react-hook-form";
import { Loader2 } from "lucide-react";
import {
  Dialog,
  DialogContent,
  DialogDescription,
  DialogHeader,
  DialogTitle,
} from "@/components/ui/dialog";
import { Input } from "@/components/ui/input";
import { Field, FieldGroup, FieldLabel } from "@/components/ui/form-field";
import { useCoePreview } from "@/hooks/useHr";
import { useFooterLogos } from "@/hooks/useAppSettings";
import { FormSelect } from "@/components/ui/FormSelect";
import { useEffect, useState } from "react";
import { ClipboardList } from "lucide-react";
import { Button } from "@/components/ui/button";
import LogCoeRequestDialog from "@/components/coe/LogCoeRequestDialog";
import CoeRequestLog from "@/components/coe/CoeRequestLog";
import { DocumentSkeleton } from "@/components/skeleton/coe/DocumentSkeleton";

const FIELDS = [
  { name: "referenceNumber", label: "Reference no.", maxLength: 50 },
  { name: "coeNumber", label: "COE no.", maxLength: 50 },
  { name: "startDate", label: "Start date (optional)", type: "date" },
  { name: "endDate", label: "End date (optional)", type: "date" },
  { name: "nameInitial", label: "Initials", maxLength: 30, wide: true },
];

// Preview + fields only. No dialog parts here, so it can render inside a Dialog
// (employee details) or directly on a page (Employee › COE tab).
// The form sits to the right of the preview. `picker` is shown at the top of the form;
// `asCard` wraps the form in a titled card (for use directly on a page).
export function CoeWorkspace({ employeeNumber, picker = null, asCard = false }) {
  const form = useForm({
    defaultValues: {
      referenceNumber: "",
      coeNumber: "",
      startDate: "",
      endDate: "",
      nameInitial: "",
      footerLogoId: "",
    },
  });

  // Left footer logo choices (Settings › COE signatory). Preselect the default once loaded.
  const { data: logos = [] } = useFooterLogos();
  const defaultLogoId = logos.find((l) => l.isDefault)?.id ?? "";
  useEffect(() => {
    if (defaultLogoId && !form.getValues("footerLogoId")) {
      form.setValue("footerLogoId", defaultLogoId);
    }
  }, [defaultLogoId, form]);

  const v = useWatch({ control: form.control });
  const chosenLogo = logos.find((l) => l.id === v.footerLogoId);
  const body = {
    startDate: v.startDate || null,
    endDate: v.endDate || null,
    referenceNumber: v.referenceNumber.trim(),
    coeNumber: v.coeNumber.trim(),
    footerLogoId: v.footerLogoId || null,
    nameInitial: v.nameInitial.trim() || null,
  };

  const ready = Boolean(
    employeeNumber && body.referenceNumber && body.coeNumber && body.nameInitial
  );
  const { url, isPending, error, generate } = useCoePreview(employeeNumber);
  const [logOpen, setLogOpen] = useState(false);

  useEffect(() => {
    if (!ready) return;
    const t = setTimeout(() => generate(body), 1200);
    return () => clearTimeout(t);
    // re-run only when the fields change: body and generate are new objects on every render
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [
    ready,
    body.startDate,
    body.endDate,
    body.referenceNumber,
    body.coeNumber,
    body.nameInitial,
    body.footerLogoId,
  ]);

  const firstError = error?.data?.errors?.[0];
  const errorMessage = firstError
    ? `${firstError.field}: ${firstError.defaultMessage}`
    : error
      ? `Couldn't generate the preview ${error.status ? `(${error.status})` : ""}: ${error.message}`
      : null;

  const emptyText = employeeNumber
    ? "Fill in the reference no., COE no. and initials to see the preview."
    : "Pick an employee to see the preview.";

  return (
    <div className="min-h-0 flex-1 overflow-y-auto lg:overflow-hidden">
      <div className="grid gap-4 p-4 lg:h-full lg:grid-cols-[1fr_380px]">
        <section className="relative h-[70vh] overflow-hidden rounded-xl border bg-zinc-300 lg:h-full dark:border-zinc-800 dark:bg-muted">
          {url ? (
            <iframe src={url} title="COE preview" className="h-full w-full" />
          ) : isPending ? (
            <DocumentSkeleton />
          ) : (
            <div className="flex h-full items-center justify-center p-6 text-center text-sm text-muted-foreground">
              {emptyText}
            </div>
          )}
          {isPending && url && (
            <div className="absolute inset-0 flex items-center justify-center bg-background/50">
              <Loader2 className="size-6 animate-spin" />
            </div>
          )}
        </section>

        <aside
          className={
            asCard
              ? "rounded-xl border border-zinc-200 bg-white p-4 lg:max-h-full lg:self-start lg:overflow-y-auto dark:border-zinc-800 dark:bg-zinc-900"
              // padding inside the scroll area so focus rings aren't clipped at its edges;
              // the negative margin keeps the fields lined up where they were
              : "-mx-1 px-1 py-1 lg:overflow-y-auto"
          }
        >
          {asCard && (
            <h2 className="mb-4 text-base font-semibold">Certificate of Employment</h2>
          )}
          <form
            onSubmit={(e) => {
              e.preventDefault();
              if (ready && !isPending) generate(body);
            }}
          >
            <FieldGroup>
              {picker}
              <div className="grid grid-cols-2 gap-4">
                {FIELDS.map(({ name, label, type = "text", maxLength, wide }) => (
                  <Field key={name} className={wide ? "col-span-2" : undefined}>
                    <FieldLabel htmlFor={name}>{label}</FieldLabel>
                    <Input
                      id={name}
                      type={type}
                      maxLength={maxLength}
                      disabled={!employeeNumber}
                      {...form.register(name)}
                      className="border-zinc-400 bg-zinc-50 shadow-sm dark:border-input dark:bg-input/30"
                    />
                  </Field>
                ))}
                <Field className="col-span-2">
                  <FieldLabel htmlFor="footerLogoId">Footer logo</FieldLabel>
                  <Controller
                    name="footerLogoId"
                    control={form.control}
                    render={({ field }) => (
                      <FormSelect
                        id="footerLogoId"
                        {...field}
                        disabled={!employeeNumber || logos.length === 0}
                        placeholder={logos.length ? "Choose a logo" : "No logos yet — add one in Settings"}
                        options={logos.map((l) => ({
                          value: l.id,
                          label: l.isDefault ? `${l.name} (default)` : l.name,
                        }))}
                        className="border-zinc-400 bg-zinc-50 shadow-sm dark:border-input dark:bg-input/30"
                      />
                    )}
                  />
                  {chosenLogo && (
                    <img src={chosenLogo.image} alt="" className="mt-1 h-10 w-auto self-start rounded border bg-white p-0.5" />
                  )}
                </Field>
              </div>
            </FieldGroup>
            {errorMessage && <p className="mt-3 text-sm text-destructive">{errorMessage}</p>}
          </form>

          {employeeNumber && (
            <>
              <Button
                type="button"
                variant="outline"
                className="mt-4 w-full"
                disabled={!body.referenceNumber || !body.coeNumber}
                onClick={() => setLogOpen(true)}
              >
                <ClipboardList className="size-4" />
                Log request
              </Button>
              <p className="mt-1 text-xs text-muted-foreground">
                Previews aren&apos;t logged. Click this when someone asked for the COE (walk-in or email).
              </p>
              <CoeRequestLog employeeNumber={employeeNumber} />
              <LogCoeRequestDialog
                open={logOpen}
                onOpenChange={setLogOpen}
                employeeNumber={employeeNumber}
                referenceNumber={body.referenceNumber}
                coeNumber={body.coeNumber}
              />
            </>
          )}
        </aside>
      </div>
    </div>
  );
}

function CoeInput({ open, onOpenChange, employeeNumber }) {
  return (
    <Dialog open={open} onOpenChange={onOpenChange}>
      <DialogContent className="flex h-dvh w-screen max-w-none flex-col gap-0 rounded-none p-0 sm:max-w-none">
        <DialogHeader className="flex-row items-center justify-between border-b border-zinc-400 px-4 py-3 pr-12 text-left dark:border-zinc-700">
          <div>
            <DialogTitle>Certificate of Employment</DialogTitle>
            <DialogDescription className="sr-only">
              Preview the certificate and edit its details.
            </DialogDescription>
          </div>
        </DialogHeader>
        <CoeWorkspace employeeNumber={employeeNumber} />
      </DialogContent>
    </Dialog>
  );
}

export default CoeInput;
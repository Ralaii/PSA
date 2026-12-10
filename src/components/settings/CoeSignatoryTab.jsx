import { useState } from "react";
import { useForm, useWatch } from "react-hook-form";
import { AlertTriangle, PenLine } from "lucide-react";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { Field } from "@/components/employeeEdit/FormField";
import { useCoeSettings, useUpdateCoeSettings } from "@/hooks/useAppSettings";
import { errorMessage } from "@/utils/apiError";
import { SettingsSection } from "./SettingsUi";
import { SignatoryFormSkeleton } from "@/components/skeleton/settings/SignatoryFormSkeleton";
import CoeFooterLogosSection from "./CoeFooterLogosSection";

const FIELDS = ["signatoryName", "signatoryPosition", "signatoryDesignation", "officeName", "issuePlace"];

const required = (label) => ({
  validate: (v) => (v && v.trim() ? true : `${label} is required`),
});
const RULES = {
  signatoryName: { ...required("Signatory name"), maxLength: { value: 150, message: "Too long" } },
  signatoryPosition: { ...required("Position title"), maxLength: { value: 150, message: "Too long" } },
  signatoryDesignation: { maxLength: { value: 150, message: "Too long" } },
  officeName: { ...required("Office name"), maxLength: { value: 255, message: "Too long" } },
  issuePlace: { ...required("Place of issue"), maxLength: { value: 100, message: "Too long" } },
};

const toValues = (s) => Object.fromEntries(FIELDS.map((f) => [f, s?.[f] ?? ""]));

const ordinal = (d) => {
  if (d >= 11 && d <= 13) return "th";
  return { 1: "st", 2: "nd", 3: "rd" }[d % 10] ?? "th";
};

const formatStamp = (iso) =>
  new Date(iso).toLocaleString("en-US", {
    month: "short", day: "numeric", year: "numeric", hour: "numeric", minute: "2-digit",
  });

// How the closing lines of the certificate will read, updated as you type.
function CertificatePreview({ control }) {
  const [name, position, designation, office, place] = useWatch({ control, name: FIELDS });
  const today = new Date();
  const day = today.getDate();
  const monthYear = today.toLocaleDateString("en-US", { month: "long", year: "numeric" });
  const blank = (v, label) =>
    v?.trim() ? v.trim() : <span className="text-zinc-400 italic">{label}</span>;

  return (
    <div className="rounded-lg border border-zinc-200 bg-[#fdfdfb] p-6 font-serif text-[13px] leading-relaxed text-zinc-800 shadow-inner dark:border-zinc-700 dark:bg-zinc-950 dark:text-zinc-200">
      <p>
        Issued this {day}
        <sup>{ordinal(day)}</sup> day of {monthYear}, {blank(place, "place of issue")}.
      </p>
      <div className="mt-8 leading-snug">
        <p className="font-bold uppercase">{blank(name, "Signatory name")}</p>
        <p>{blank(position, "Position title")}</p>
        {designation?.trim() && <p>{designation.trim()}</p>}
        <p>{blank(office, "Office name")}</p>
      </div>
    </div>
  );
}

// Mounted only once the saved values are loaded, with them as defaultValues.
// Don't call form.reset() here: it drops the registered fields, and Base UI's <Input>
// keeps one merged ref, so they never register again and typing is ignored.
// To reload values, the parent remounts this with a new key instead.
function CoeSignatoryForm({ data, onSaved, onReset }) {
  const save = useUpdateCoeSettings();
  const form = useForm({ defaultValues: toValues(data) });
  const { register, handleSubmit, control, formState: { errors, isDirty } } = form;

  const onSubmit = handleSubmit(async (values) => {
    try {
      await save.mutateAsync(values); // refetches the settings before resolving
      onSaved();
    } catch {
      // the toast shows the server's message
    }
  });

  return (
    <form onSubmit={onSubmit} noValidate className="grid gap-6 p-5 lg:grid-cols-[minmax(0,1fr)_minmax(0,22rem)]">
      <div className="space-y-4">
        <div className="grid gap-4 sm:grid-cols-2">
          <Field label="Signatory name" htmlFor="signatoryName" error={errors.signatoryName}>
            <Input id="signatoryName" placeholder="Juan A. Dela Cruz" aria-invalid={!!errors.signatoryName}
              {...register("signatoryName", RULES.signatoryName)} />
          </Field>
          <Field label="Position title" htmlFor="signatoryPosition" error={errors.signatoryPosition}>
            <Input id="signatoryPosition" placeholder="Chief Statistical Specialist" aria-invalid={!!errors.signatoryPosition}
              {...register("signatoryPosition", RULES.signatoryPosition)} />
          </Field>
          <Field
            label="Designation (optional)"
            htmlFor="signatoryDesignation"
            error={errors.signatoryDesignation}
            hint="e.g. Officer-in-Charge. Leave empty if the signatory holds the post permanently."
          >
            <Input id="signatoryDesignation" placeholder="Officer-in-Charge" aria-invalid={!!errors.signatoryDesignation}
              {...register("signatoryDesignation", RULES.signatoryDesignation)} />
          </Field>
          <Field label="Place of issue" htmlFor="issuePlace" error={errors.issuePlace} hint="Shown in “Issued this … day of …, ___.”">
            <Input id="issuePlace" placeholder="Makati City" aria-invalid={!!errors.issuePlace}
              {...register("issuePlace", RULES.issuePlace)} />
          </Field>
        </div>
        <Field label="Office / branch name" htmlFor="officeName" error={errors.officeName}>
          <Input id="officeName" placeholder="NCR Provincial Statistical Office III" aria-invalid={!!errors.officeName}
            {...register("officeName", RULES.officeName)} />
        </Field>

        <div className="flex flex-wrap items-center justify-between gap-3 border-t border-zinc-200 pt-4 dark:border-zinc-800">
          <p className="text-xs text-muted-foreground">
            {data.updatedAt
              ? <>Last changed {formatStamp(data.updatedAt)}{data.updatedBy ? <> by <span className="font-medium">{data.updatedBy}</span></> : null}</>
              : "Not changed since setup."}
          </p>
          <div className="flex gap-2">
            <Button type="button" variant="outline" size="lg" disabled={!isDirty || save.isPending}
              onClick={onReset}>
              Reset
            </Button>
            <Button type="submit" size="lg" disabled={!isDirty || save.isPending}>
              {save.isPending ? "Saving…" : "Save signatory"}
            </Button>
          </div>
        </div>
      </div>

      <div>
        <p className="mb-2 text-xs font-medium text-muted-foreground">Preview on the certificate</p>
        <CertificatePreview control={control} />
      </div>
    </form>
  );
}

function CoeSignatoryTab() {
  const { data, isPending, isError, error, refetch } = useCoeSettings();
  // bumped to remount the form: after a save (take the cleaned-up values) and on Reset
  const [formKey, setFormKey] = useState(0);
  const remount = () => setFormKey((k) => k + 1);

  if (isPending) return <SignatoryFormSkeleton />;
  if (isError) {
    return (
      <div className="space-y-3">
        <p className="text-sm text-destructive">{errorMessage(error)}</p>
        <Button variant="outline" onClick={() => refetch()}>Try again</Button>
      </div>
    );
  }

  const missing = !data.signatoryName || !data.signatoryPosition;

  return (
    <div className="space-y-6">
      {missing && (
        <div role="alert" className="flex gap-3 rounded-xl border border-amber-300 bg-amber-50 p-4 text-sm text-amber-900 dark:border-amber-500/40 dark:bg-amber-500/10 dark:text-amber-200">
          <AlertTriangle className="mt-0.5 size-4 shrink-0" />
          <p>
            <span className="font-medium">No signatory yet.</span> COEs still generate, but with a blank
            signature line until the signatory&apos;s name and position title are saved here.
          </p>
        </div>
      )}

      <SettingsSection
        icon={PenLine}
        title="COE signatory"
        description="Who signs the Certificate of Employment. Update this when the branch head or officer-in-charge changes; every COE generated after saving uses the new details."
        bodyClassName=""
      >
        <CoeSignatoryForm key={formKey} data={data} onSaved={remount} onReset={remount} />
      </SettingsSection>

      <CoeFooterLogosSection />
    </div>
  );
}

export default CoeSignatoryTab;

import { Controller, useFormContext, useWatch } from "react-hook-form";
import { Label } from "@/components/ui/label";
import { Textarea } from "@/components/ui/textarea";
import { useSectionAutoSave } from "@/hooks/useSectionAutoSave";
import { jobPostingPicker } from "@/hooks/useApplicationForm";
import EntityCombobox from "../ui/EntityCombobox";
import { applicationFormService } from "@/services/ApplicantFormService";
import FormSection from "./FormSection";
import { FormSelect } from "../ui/FormSelect";

const YES_NO = [{ value: "false", label: "No" }, { value: "true", label: "Yes" }];

export default function InfoSection({ enabled }) {
  const { control, register, formState: { errors } } = useFormContext();
  const { status, error } = useSectionAutoSave({
    control, name: "info", save: applicationFormService.saveInfo, enabled,
  });
  const previouslyEmployed = useWatch({ control, name: "info.previouslyEmployed" });

  return (
    <FormSection id="info" title="Application Info" status={status} error={error}>
      <div className="grid gap-4 md:grid-cols-2">
        <div className="flex flex-col gap-1.5">
          <Label htmlFor="info.posting">Position Applying For *</Label>
          {/* EntityCombobox has no disabled prop, so block it once submitted */}
          <div className={enabled ? "" : "pointer-events-none opacity-60"}>
            <Controller
              name="info.posting"
              control={control}
              rules={{ required: "Select a position" }}
              render={({ field }) => (
                <EntityCombobox
                  id="info.posting"
                  picker={jobPostingPicker}
                  value={field.value}
                  onChange={field.onChange}
                />
              )}
            />
          </div>
          {errors.info?.posting && (
            <p className="text-xs text-destructive">{errors.info.posting.message}</p>
          )}
        </div>

        <div className="flex flex-col gap-1.5">
          <Label htmlFor="info.previouslyEmployed">Have you worked for us before?</Label>
          <Controller
            name="info.previouslyEmployed"
            control={control}
            render={({ field }) => (
              <FormSelect
                id="info.previouslyEmployed"
                className="h-10"
                options={YES_NO}
                value={String(field.value)}
                onChange={(v) => field.onChange(v === "true")}
                onBlur={field.onBlur}
                ref={field.ref}
              />
            )}
          />
        </div>
      </div>

      {previouslyEmployed && (
        <div className="flex flex-col gap-1.5">
          <Label htmlFor="info.previousEmploymentDetails">Tell us about your previous employment</Label>
          <Textarea id="info.previousEmploymentDetails" rows={3} {...register("info.previousEmploymentDetails")} />
        </div>
      )}
    </FormSection>
  );
}
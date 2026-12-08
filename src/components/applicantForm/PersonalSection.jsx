import { useFormContext } from "react-hook-form";
import { useSectionAutoSave } from "@/hooks/useSectionAutoSave";
import FormSection from "./FormSection";
import TextField from "./TextField";
import { applicationFormService } from "@/services/ApplicantFormService";

export default function PersonalSection({ enabled }) {
  const { control } = useFormContext();
  const { status, error } = useSectionAutoSave({
    control, name: "personal", save: applicationFormService.savePersonal, enabled,
  });

  return (
    <FormSection id="personal" title="Personal Info" status={status} error={error}>
      <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-4">
        <TextField name="personal.firstName" label="First Name" required />
        <TextField name="personal.middleName" label="Middle Name" />
        <TextField name="personal.lastName" label="Last Name" required />
        <TextField name="personal.nameExt" label="Name Ext (Jr., Sr., III)" placeholder="Leave blank if not applicable" />
      </div>
    </FormSection>
  );
}
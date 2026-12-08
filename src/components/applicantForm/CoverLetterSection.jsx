import { useFormContext } from "react-hook-form";
import { Label } from "@/components/ui/label";
import { useSectionAutoSave } from "@/hooks/useSectionAutoSave";
import FormSection from "./FormSection";
import { Textarea } from "../ui/textarea";
import { applicationFormService } from "@/services/ApplicantFormService";

export default function CoverLetterSection({ enabled }) {
  const { control, register } = useFormContext();
  const { status, error } = useSectionAutoSave({
    control, name: "coverLetter", save: applicationFormService.saveCoverLetter, enabled,
  });

  return (
    <FormSection id="coverLetter" title="Cover Letter" status={status} error={error}>
      <div className="flex flex-col gap-1.5">
        <Label htmlFor="coverLetter">Tell us why you are a good fit</Label>
        <Textarea id="coverLetter" rows={7} placeholder="Write your cover letter here" {...register("coverLetter")} />
      </div>
    </FormSection>
  );
}
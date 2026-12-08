import { useFormContext } from "react-hook-form";
import FormSection from "./FormSection";
import TextField from "./TextField";
import { useSectionAutoSave } from "@/hooks/useSectionAutoSave";
import { applicationFormService } from "@/services/ApplicantFormService";

const EMAIL = { pattern: { value: /^\S+@\S+\.\S+$/, message: "Enter a valid email" } };

export default function ContactSection({ enabled }) {
  const { control } = useFormContext();
  const { status, error } = useSectionAutoSave({
    control, name: "contact", save: applicationFormService.saveContact, enabled,
  });

  return (
    <FormSection id="contact" title="Contact Info" status={status} error={error}>
      <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-4">
        <TextField name="contact.houseNum" label="House / Unit No." />
        <TextField name="contact.street" label="Street" />
        <TextField name="contact.subdivision" label="Subdivision / Village" />
        <TextField name="contact.barangay" label="Barangay" />
        <TextField name="contact.cityMunicipality" label="City / Municipality" required />
        <TextField name="contact.province" label="Province" required />
        <TextField name="contact.postalCode" label="Zip / Postal Code" />
        <TextField name="contact.onlineReferences" label="Online References" placeholder="LinkedIn, social media, website" />
        <TextField name="contact.email" label="Email" type="email" required rules={EMAIL} />
        <TextField name="contact.contactNumber" label="Contact Number" required />
        <TextField name="contact.altEmail" label="Alternate Email" type="email" rules={EMAIL} />
        <TextField name="contact.altContactNumber" label="Alternate Contact Number" />
      </div>
    </FormSection>
  );
}
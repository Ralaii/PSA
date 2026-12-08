import { Input } from "@/components/ui/input";
import { Field } from "./FormField";
import { rules } from "@/config/employee/employeeEditFormRule";

const CLEAR_HINT = "9, 12 or 14 digits. Clear a field to remove the saved number.";

function EmployeeEditGovIdsContent({ form, tinHint = CLEAR_HINT }) {
  const { register, formState: { errors } } = form;
  return (
    <div className="grid gap-4 md:grid-cols-2">
      <Field label="Pag-IBIG MID" htmlFor="pagibigNum" error={errors.pagibigNum} hint="12 digits">
        <Input id="pagibigNum" inputMode="numeric" aria-invalid={!!errors.pagibigNum} {...register("pagibigNum", rules.pagibigNum)} />
      </Field>
      <Field label="PhilHealth PIN" htmlFor="philhealthNum" error={errors.philhealthNum} hint="12 digits">
        <Input id="philhealthNum" inputMode="numeric" aria-invalid={!!errors.philhealthNum} {...register("philhealthNum", rules.philhealthNum)} />
      </Field>
      <Field label="PhilSys number" htmlFor="philsysNum" error={errors.philsysNum} hint="16 digits">
        <Input id="philsysNum" inputMode="numeric" aria-invalid={!!errors.philsysNum} {...register("philsysNum", rules.philsysNum)} />
      </Field>
      <Field label="TIN" htmlFor="tinNum" error={errors.tinNum} hint={tinHint}>
        <Input id="tinNum" inputMode="numeric" aria-invalid={!!errors.tinNum} {...register("tinNum", rules.tinNum)} />
      </Field>
    </div>
  );
}

export default EmployeeEditGovIdsContent;
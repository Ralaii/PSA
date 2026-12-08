import { Input } from "@/components/ui/input";
import { Controller } from "react-hook-form";
import { FormSelect } from "@/components/ui/FormSelect";
import { useBranches } from "@/hooks/useBranch";
import { Field } from "./FormField";
import { rules } from "@/config/employee/employeeEditFormRule";

function EmployeeEditEmploymentContent({ form, employee }) {
  const { register, control, formState: { errors } } = form;
  const branches = useBranches();

  const options = [...(branches.data ?? [])];
  if (employee.branchId && !options.some((b) => b.id === employee.branchId)) {
    options.unshift({ id: employee.branchId, name: employee.branchName });
  }

  return (
    <div className="grid gap-4 md:grid-cols-2">
      <Field label="Department" htmlFor="department" error={errors.department}>
        <Input id="department" aria-invalid={!!errors.department} {...register("department", rules.department)} />
      </Field>
      <Field label="Branch / location" htmlFor="branchId" error={errors.branchId}>
        <Controller
          name="branchId"
          control={control}
          render={({ field }) => (
            <FormSelect
              id="branchId"
              placeholder="Select branch"
              options={options.map((b) => ({ value: b.id, label: b.name }))}
              {...field}
            />
          )}
        />
      </Field>
      <Field label="Hire date" htmlFor="hireDate" error={errors.hireDate}>
        <Input id="hireDate" type="date" {...register("hireDate")} />
      </Field>
      <Field label="Position" htmlFor="position" hint="Position and status changes are tracked in Employment history.">
        <Input id="position" value={employee.position ?? ""} disabled readOnly />
      </Field>
    </div>
  );
}

export default EmployeeEditEmploymentContent;
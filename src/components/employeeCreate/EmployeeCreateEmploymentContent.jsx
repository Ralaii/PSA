import { Input } from "@/components/ui/input";
import { Controller } from "react-hook-form";
import { FormSelect } from "@/components/ui/FormSelect";
import PositionCombobox from "@/components/ui/PositionCombobox";
import { useBranches } from "@/hooks/useBranch";
import { Field, SectionTitle } from "@/components/employeeEdit/FormField";
import { createRules as rules } from "@/config/employee/employeeCreateForm";

function EmployeeCreateEmploymentContent({ form }) {
  const { register, control, formState: { errors } } = form;
  const branches = useBranches();
  const branchOptions = [
    { value: "", label: "No branch yet" },
    ...(branches.data ?? []).map((b) => ({ value: b.id, label: b.name })),
  ];

  return (
    <div>
      <SectionTitle>Employment</SectionTitle>
      <div className="grid gap-4 md:grid-cols-2">
        <Field label="Employee number" htmlFor="employeeNumber" error={errors.employeeNumber}>
          <Input
            id="employeeNumber"
            aria-invalid={!!errors.employeeNumber}
            {...register("employeeNumber", rules.employeeNumber)}
          />
        </Field>
        <Field
          label="Position"
          htmlFor="positionId"
          error={errors.positionId}
          hint="Not in the list? Type the name and choose Add."
        >
          <Controller
            name="positionId"
            control={control}
            rules={rules.positionId}
            render={({ field }) => (
              <PositionCombobox id="positionId" invalid={!!errors.positionId} {...field} />
            )}
          />
        </Field>
        <Field label="Department" htmlFor="department" error={errors.department}>
          <Input id="department" aria-invalid={!!errors.department} {...register("department", rules.department)} />
        </Field>
        <Field label="Branch / location" htmlFor="branchId" error={errors.branchId}>
          <Controller
            name="branchId"
            control={control}
            render={({ field }) => (
              <FormSelect id="branchId" placeholder="No branch yet" options={branchOptions} {...field} />
            )}
          />
        </Field>
        <Field label="Hire date" htmlFor="hireDate" error={errors.hireDate}>
          <Input id="hireDate" type="date" aria-invalid={!!errors.hireDate} {...register("hireDate", rules.hireDate)} />
        </Field>
        <Field label="Status" htmlFor="status" hint="New hires start as Employed on a contractual basis.">
          <Input id="status" value="Employed · Contractual" disabled readOnly />
        </Field>
      </div>

      <div className="my-6" />

      <SectionTitle>First contract</SectionTitle>
      <div className="grid gap-4 md:grid-cols-2">
        <Field
          label="Contract start"
          htmlFor="contractStartDate"
          error={errors.contractStartDate}
          hint="Leave empty to start on the hire date."
        >
          <Input
            id="contractStartDate"
            type="date"
            aria-invalid={!!errors.contractStartDate}
            {...register("contractStartDate", rules.contractStartDate)}
          />
        </Field>
        <Field
          label="Contract end"
          htmlFor="contractEndDate"
          error={errors.contractEndDate}
          hint="Leave empty for an open-ended contract."
        >
          <Input
            id="contractEndDate"
            type="date"
            aria-invalid={!!errors.contractEndDate}
            {...register("contractEndDate", rules.contractEndDate)}
          />
        </Field>
      </div>
    </div>
  );
}

export default EmployeeCreateEmploymentContent;

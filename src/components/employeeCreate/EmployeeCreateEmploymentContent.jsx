import { useEffect, useRef } from "react";
import { Input } from "@/components/ui/input";
import { Button } from "@/components/ui/button";
import { Controller, useWatch } from "react-hook-form";
import { useNextEmployeeNumber } from "@/hooks/useEmployees";
import { FormSelect } from "@/components/ui/FormSelect";
import PositionCombobox from "@/components/ui/PositionCombobox";
import { useBranches } from "@/hooks/useBranch";
import { Field, SectionTitle } from "@/components/employeeEdit/FormField";
import { createRules as rules } from "@/config/employee/employeeCreateForm";
import { PdfPicker } from "@/components/contracts/contractUi";
import { pdfProblem } from "@/components/contracts/contractUtils";

function EmployeeCreateEmploymentContent({ form }) {
  const { register, control, setValue, getValues, formState: { errors } } = form;
  const branches = useBranches();

  // SR-<hire year>-<number>, filled in until the user types their own number
  const hireDate = useWatch({ control, name: "hireDate" });
  const suggestion = useNextEmployeeNumber(hireDate);
  const lastSuggested = useRef("");
  useEffect(() => {
    const next = suggestion.data;
    if (!next) return;
    const current = getValues("employeeNumber");
    if (!current || current === lastSuggested.current) {
      setValue("employeeNumber", next, { shouldValidate: !!current, shouldDirty: true });
    }
    lastSuggested.current = next;
  }, [suggestion.data, getValues, setValue]);
  const applySuggestion = () =>
    suggestion.data && setValue("employeeNumber", suggestion.data, { shouldValidate: true, shouldDirty: true });
  const branchOptions = [
    { value: "", label: "No branch yet" },
    ...(branches.data ?? []).map((b) => ({ value: b.id, label: b.name })),
  ];

  return (
    <div>
      <SectionTitle>Employment</SectionTitle>
      <div className="grid gap-4 md:grid-cols-2">
        <Field
          label="Employee number"
          htmlFor="employeeNumber"
          error={errors.employeeNumber}
          hint="Suggested from the hire year (SR-year-number); you can change it."
        >
          <div className="flex gap-2">
            <Input
              id="employeeNumber"
              aria-invalid={!!errors.employeeNumber}
              {...register("employeeNumber", rules.employeeNumber)}
            />
            <Button type="button" variant="outline" className="h-auto shrink-0" onClick={applySuggestion}
              disabled={!suggestion.data} title={suggestion.data ? `Use ${suggestion.data}` : undefined}>
              Suggest
            </Button>
          </div>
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
        <div className="md:col-span-2">
          <Field
            label="Contract file (optional)"
            error={errors.contractFile}
            hint="Attached to this first contract. You can also upload it later from their Contracts tab."
          >
            <Controller
              name="contractFile"
              control={control}
              rules={{ validate: (f) => (f ? pdfProblem(f) ?? true : true) }}
              render={({ field }) => (
                <PdfPicker file={field.value || null} onChange={(f) => field.onChange(f ?? "")} invalid={!!errors.contractFile} />
              )}
            />
          </Field>
        </div>
      </div>
    </div>
  );
}

export default EmployeeCreateEmploymentContent;

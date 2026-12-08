import { Input } from "@/components/ui/input";
import { NativeSelect } from "@/components/ui/NativeSelect";
import { GENDERS } from "@/config/gender";
import { CIVIL_STATUSES } from "@/config/civil_status";
import { Field, SectionTitle } from "./FormField";
import { rules } from "@/config/employee/employeeEditFormRule";

function EmployeeEditGeneralContent({ form }) {
  const { register, formState: { errors } } = form;
  return (
    <div>
      <SectionTitle>Personal</SectionTitle>
      <div className="grid gap-4 md:grid-cols-2">
        <Field label="First name" htmlFor="firstName" error={errors.firstName}>
          <Input id="firstName" aria-invalid={!!errors.firstName} {...register("firstName", rules.firstName)} />
        </Field>
        <Field label="Last name" htmlFor="lastName" error={errors.lastName}>
          <Input id="lastName" aria-invalid={!!errors.lastName} {...register("lastName", rules.lastName)} />
        </Field>
        <Field label="Middle name" htmlFor="middleName" error={errors.middleName}>
          <Input id="middleName" {...register("middleName")} />
        </Field>
        <Field label="Birth date" htmlFor="birthDate" error={errors.birthDate}>
          <Input id="birthDate" type="date" aria-invalid={!!errors.birthDate} {...register("birthDate", rules.birthDate)} />
        </Field>
        <Field label="Gender" htmlFor="gender" error={errors.gender}>
          <NativeSelect id="gender" {...register("gender")}>
            <option value="" disabled>Select gender</option>
            {GENDERS.map((g) => <option key={g.value} value={g.value}>{g.label}</option>)}
          </NativeSelect>
        </Field>
        <Field label="Civil status" htmlFor="civilStatus" error={errors.civilStatus}>
          <NativeSelect id="civilStatus" {...register("civilStatus")}>
            <option value="" disabled>Select civil status</option>
            {CIVIL_STATUSES.map((c) => <option key={c.value} value={c.value}>{c.label}</option>)}
          </NativeSelect>
        </Field>
      </div>

      <div className="my-6" />

      <SectionTitle>Contact</SectionTitle>
      <div className="grid gap-4 md:grid-cols-2">
        <Field label="Email" htmlFor="email" error={errors.email}>
          <Input id="email" type="email" aria-invalid={!!errors.email} {...register("email", rules.email)} />
        </Field>
        <Field label="Mobile" htmlFor="phoneNum" error={errors.phoneNum}>
          <Input
            id="phoneNum"
            inputMode="numeric"
            placeholder="09171234567"
            aria-invalid={!!errors.phoneNum}
            {...register("phoneNum", rules.phoneNum)}
          />
        </Field>
        <Field label="Telephone" htmlFor="telephoneNum" error={errors.telephoneNum}>
          <Input id="telephoneNum" aria-invalid={!!errors.telephoneNum} {...register("telephoneNum", rules.telephoneNum)} />
        </Field>
      </div>
    </div>
  );
}

export default EmployeeEditGeneralContent;
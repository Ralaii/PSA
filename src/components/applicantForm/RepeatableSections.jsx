import { Controller, useFieldArray, useFormContext, useWatch } from "react-hook-form";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import FormSection from "./FormSection";
import { FormSelect } from "../ui/FormSelect";
import { useSectionAutoSave } from "@/hooks/useSectionAutoSave";
import { EMPTY_EDU, EMPTY_WORK } from "@/config/applicant/ApplicantFormDefault";
import { applicationFormService } from "@/services/ApplicantFormService";
import { EDU_COLUMNS, WORK_COLUMNS } from "@/config/applicant/applicantFormColumn";

const blank = (v) => v === "" || v == null;
const str = (v) => (blank(v) ? null : v);
const num = (v) => (blank(v) ? null : Number(v));
const filled = (row, keys) => keys.some((k) => !blank(row[k]));

// what the API expects: no UI-only flags, empty strings turned into null
const saveWork = (rows) =>
  applicationFormService.saveWorkHistory(
    (rows ?? [])
      .filter((r) => filled(r, ["positionTitle", "companyName", "startDate", "endDate"]))
      .map((r) => ({
        positionTitle: str(r.positionTitle),
        companyName: str(r.companyName),
        startDate: str(r.startDate),
        endDate: r.present ? null : str(r.endDate),
      }))
  );

const saveEducation = (rows) =>
  applicationFormService.saveEducation(
    (rows ?? [])
      .filter((r) => filled(r, ["educationLevel", "schoolName", "course", "yearFrom", "yearTo"]))
      .map((r) => ({
        educationLevel: str(r.educationLevel),
        schoolName: str(r.schoolName),
        course: str(r.course),
        yearFrom: num(r.yearFrom),
        yearTo: num(r.yearTo),
      }))
  );

function Cell({ name, column, disabled }) {
  const { register, control } = useFormContext();
  if (column.options) {
    return (
      <Controller
        name={name}
        control={control}
        render={({ field }) => (
          <FormSelect
            aria-label={column.label}
            className="h-10"
            placeholder="Select level"
            options={column.options.map(([value, label]) => ({ value, label }))}
            {...field}
          />
        )}
      />
    );
  }
  return (
    <Input
      className="h-10"
      type={column.type ?? "text"}
      aria-label={column.label}
      placeholder={column.placeholder ?? column.label}
      disabled={disabled}
      {...register(name)}
    />
  );
}

function Row({ name, index, columns, hasPresent, onRemove }) {
  const { register, setValue, control } = useFormContext();
  const present = useWatch({ control, name: `${name}.${index}.present` });

  return (
    <div
      className="grid items-center gap-2"
      style={{ gridTemplateColumns: `repeat(${columns.length}, minmax(0, 1fr)) 170px` }}
    >
      {columns.map((c) => (
        <Cell
          key={c.key}
          name={`${name}.${index}.${c.key}`}
          column={c}
          disabled={hasPresent && c.key === "endDate" && present}
        />
      ))}
      <div className="flex items-center gap-2 text-sm">
        {hasPresent && (
          <label className="flex items-center gap-1.5">
            <input
              type="checkbox"
              {...register(`${name}.${index}.present`, {
                onChange: (e) => e.target.checked && setValue(`${name}.${index}.endDate`, ""),
              })}
            />
            Present
          </label>
        )}
        <Button type="button" variant="outline" size="sm" onClick={onRemove}>Remove</Button>
      </div>
    </div>
  );
}

function RepeatableSection({ id, name, title, addLabel, columns, emptyRow, hasPresent, save, enabled }) {
  const { control } = useFormContext();
  const { fields, append, remove } = useFieldArray({ control, name });
  const { status, error } = useSectionAutoSave({ control, name, save, enabled });
  const template = `repeat(${columns.length}, minmax(0, 1fr)) 170px`;

  return (
    <FormSection
      id={id}
      title={title}
      status={status}
      error={error}
      action={
        <Button type="button" variant="outline" size="sm" onClick={() => append(emptyRow)}>
          {addLabel}
        </Button>
      }
    >
      {fields.length === 0 ? (
        <p className="text-sm text-muted-foreground">No entries yet.</p>
      ) : (
        <>
          <div className="grid gap-2 rounded-md bg-muted px-2 py-2 text-xs font-semibold" style={{ gridTemplateColumns: template }}>
            {columns.map((c) => <span key={c.key}>{c.label}</span>)}
            <span />
          </div>
          {fields.map((f, i) => (
            <Row key={f.id} name={name} index={i} columns={columns} hasPresent={hasPresent} onRemove={() => remove(i)} />
          ))}
        </>
      )}
    </FormSection>
  );
}

export function WorkHistorySection({ enabled }) {
  return (
    <RepeatableSection
      id="workHistory" name="workHistory" title="Work History" addLabel="Add job"
      columns={WORK_COLUMNS} emptyRow={EMPTY_WORK} hasPresent save={saveWork} enabled={enabled}
    />
  );
}

export function EducationSection({ enabled }) {
  return (
    <RepeatableSection
      id="education" name="education" title="Educational Background" addLabel="Add school"
      columns={EDU_COLUMNS} emptyRow={EMPTY_EDU} save={saveEducation} enabled={enabled}
    />
  );
}
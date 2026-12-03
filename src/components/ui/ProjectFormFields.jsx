import { useId } from "react";
import { Controller } from "react-hook-form";
import { Input } from "@/components/ui/input";
import { Textarea } from "@/components/ui/textarea";
import { Label } from "@/components/ui/label";
import EntityCombobox from "@/components/ui/EntityCombobox";
import { projectStatusPicker } from "@/config/auth/project/projectStatusPicker";

function Field({ id, label, error, children }) {
  return (
    <div className="space-y-2.5">
      <Label htmlFor={id}>{label}</Label>
      {children}
      {error && <p className="text-xs text-red-600 dark:text-red-400">{error}</p>}
    </div>
  );
}

function ReadOnly({ label, value }) {
  return (
    <div className="rounded-lg bg-muted px-4 py-3">
      <p className="text-xs text-muted-foreground">{label}</p>
      <p className="truncate text-sm font-semibold">{value || "—"}</p>
    </div>
  );
}

export function ProjectFormFields({ register, control, errors, startDate, project }) {
  const uid = useId();
  const editing = Boolean(project);

  return (
    <>
      <div className="grid grid-cols-2 gap-3">
        {editing ? (
          <>
            <ReadOnly label="Project No." value={project.projectNumber} />
            <ReadOnly label="Project Name" value={project.name} />
          </>
        ) : (
          <>
            <Field id={`${uid}-number`} label="Project Number" error={errors.projectNumber?.message}>
              <Input id={`${uid}-number`} className="h-11" placeholder="e.g. PRJ-000"
                {...register("projectNumber", {
                  validate: (v) => v.trim() !== "" || "Enter a project number.",
                })} />
            </Field>
            <Field id={`${uid}-name`} label="Project Name" error={errors.name?.message}>
              <Input id={`${uid}-name`} className="h-11" placeholder="e.g. National ID System"
                {...register("name", {
                  validate: (v) => v.trim() !== "" || "Enter a project name.",
                })} />
            </Field>
          </>
        )}
      </div>

      <div className="grid grid-cols-2 gap-3">
        <Field id={`${uid}-start`} label="Start Date" error={errors.startDate?.message}>
          <Input id={`${uid}-start`} type="date" className="h-11 dark:[color-scheme:dark]"
            {...register("startDate", { required: "Enter a start date.", deps: ["endDate"] })} />
        </Field>
        <Field id={`${uid}-end`} label="End Date (optional)" error={errors.endDate?.message}>
          <Input id={`${uid}-end`} type="date" min={startDate || undefined}
            className="h-11 dark:[color-scheme:dark]"
            {...register("endDate", {
              validate: (v) =>
                !v || !startDate || v >= startDate || "End date can't be before the start date.",
            })} />
        </Field>
      </div>

      <Field id={`${uid}-status`} label="Status" error={errors.status?.message}>
        <Controller
          name="status"
          control={control}
          rules={{ required: "Choose a status." }}
          render={({ field }) => (
            <EntityCombobox
              id={`${uid}-status`}
              picker={projectStatusPicker}
              value={field.value}
              onChange={field.onChange}
            />
          )}
        />
      </Field>

      <Field id={`${uid}-desc`} label="Description" error={errors.description?.message}>
        <Textarea id={`${uid}-desc`} rows={4} placeholder="What is this project about?"
          className="field-sizing-fixed max-h-48 w-full resize-none overflow-y-auto [overflow-wrap:anywhere]"
          {...register("description", {
            validate: (v) => v.trim() !== "" || "Enter a description.",
          })} />
      </Field>
    </>
  );
}
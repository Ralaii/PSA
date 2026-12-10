import { useEffect, useMemo } from "react";
import { Controller, useForm, useWatch } from "react-hook-form";
import { Button } from "@/components/ui/button";
import {
  Dialog,
  DialogContent,
  DialogDescription,
  DialogFooter,
  DialogHeader,
  DialogTitle,
} from "@/components/ui/dialog";
import { Input } from "@/components/ui/input";
import PositionCombobox from "@/components/ui/PositionCombobox";
import { Field } from "@/components/employeeEdit/FormField";
import { useSaveContract } from "@/hooks/useContracts";
import { useEmployee } from "@/hooks/useEmployees";
import SurveyPicker from "./SurveyPicker";
import RehireWarning from "./RehireWarning";
import { addDays } from "./contractUtils";

const blank = (suggestedStart) => ({
  title: "",
  positionId: "",
  startDate: suggestedStart ?? "",
  endDate: "",
  trainingStart: "",
  trainingEnd: "",
  trainingHours: "",
  projects: [],
});

const fromContract = (c) => ({
  title: c.title ?? "",
  positionId: c.positionId ?? "",
  startDate: c.startDate ?? "",
  endDate: c.endDate ?? "",
  trainingStart: c.trainingStart ?? "",
  trainingEnd: c.trainingEnd ?? "",
  trainingHours: c.trainingHours ?? "",
  projects: c.projects ?? [],
});

/**
 * The employee number each chosen survey gives this person: separate from their PSA employee
 * number, and saved on their membership in that survey. Prefilled when they're already a member.
 */
function SurveyNumbers({ projects, numFor, showMissing, onChange }) {
  return (
    <div className="mt-1 space-y-2 rounded-lg border border-border p-3">
      <p className="text-xs text-muted-foreground">Project employee no. given by each survey</p>
      {projects.map((p) => {
        const value = numFor(p);
        return (
          <div key={p.id} className="grid gap-1.5 sm:grid-cols-[minmax(0,1fr)_minmax(0,14rem)] sm:items-center sm:gap-3">
            <label htmlFor={`project-emp-num-${p.id}`} className="truncate text-sm" title={p.name}>
              {p.name}
              {p.projectNumber && <span className="text-muted-foreground"> · {p.projectNumber}</span>}
            </label>
            <Input
              id={`project-emp-num-${p.id}`}
              placeholder="Project employee no."
              autoComplete="off"
              maxLength={255}
              value={value}
              aria-invalid={showMissing && !value.trim()}
              onChange={(e) => onChange(p.id, e.target.value)}
            />
          </div>
        );
      })}
    </div>
  );
}

/**
 * Add a contract, or edit one (`contract` set). `latestEnd` suggests the day after the
 * person's latest contract as the new start.
 */
function ContractFormDialog({
  open, onOpenChange, employeeId, contract, latestEnd, defaults, rehireFlags = [],
  // Contracts page: `picker` chooses the employee above the form; `locked` keeps the
  // fields disabled until they're chosen and their contracts have loaded
  picker = null, locked = false,
}) {
  const save = useSaveContract(employeeId);
  const form = useForm({ defaultValues: blank() });
  const { register, control, handleSubmit, reset, formState: { errors } } = form;

  useEffect(() => {
    if (!open) return;
    reset(contract ? fromContract(contract) : { ...blank(latestEnd ? addDays(latestEnd, 1) : ""), ...defaults });
  }, [open, contract, latestEnd, defaults, reset]);

  // the number each survey already gave this person (their latest membership there)
  const { data: employee } = useEmployee(employeeId);
  const knownNums = useMemo(() => {
    const latest = {};
    for (const m of employee?.projects ?? []) {
      const prev = latest[m.projectId];
      if (m.projectEmployeeNum && (!prev || (m.startDate ?? "") >= (prev.startDate ?? ""))) latest[m.projectId] = m;
    }
    return Object.fromEntries(Object.entries(latest).map(([id, m]) => [id, m.projectEmployeeNum]));
  }, [employee]);
  const numFor = (p) => p.projectEmployeeNum ?? knownNums[p.id] ?? "";

  const start = useWatch({ control, name: "startDate" });
  const trainingStart = useWatch({ control, name: "trainingStart" });

  const submit = handleSubmit(async (v) => {
    const body = {
      title: v.title.trim() || null,
      positionId: v.positionId,
      startDate: v.startDate,
      endDate: v.endDate,
      trainingStart: v.trainingStart || null,
      trainingEnd: v.trainingEnd || null,
      trainingHours: v.trainingHours === "" ? null : Number(v.trainingHours),
      projectIds: v.projects.map((p) => p.id),
      projectEmployeeNums: Object.fromEntries(v.projects.map((p) => [p.id, numFor(p).trim()])),
    };
    try {
      await save.mutateAsync({ id: contract?.id, body });
      onOpenChange(false);
    } catch {
      // the toast shows the server's message (e.g. overlapping dates)
    }
  });

  return (
    <Dialog open={open} onOpenChange={(o) => !save.isPending && onOpenChange(o)}>
      <DialogContent className="max-h-[90vh] overflow-y-auto sm:max-w-2xl">
        <DialogHeader>
          <DialogTitle>{contract ? "Edit contract" : "Add contract"}</DialogTitle>
          <DialogDescription>
            Contracts of the same person can&apos;t share any day. Use an extension to move an existing contract&apos;s end date.
          </DialogDescription>
        </DialogHeader>

        {picker}

        {!contract && (
          <RehireWarning flags={rehireFlags}
            intro="Before rehiring: this person was tagged Unsatisfactory on an earlier contract." />
        )}

        <form id="contract-form" onSubmit={submit} noValidate>
          {/* `disabled` turns off every field at once; min-w-0 undoes fieldset's min-content width */}
          <fieldset disabled={locked} className="grid min-w-0 gap-4 disabled:opacity-60 md:grid-cols-2">
          <div className="md:col-span-2">
            <Field label="Contract title (optional)" htmlFor="title" error={errors.title}>
              <Input id="title" placeholder="e.g. Enumerator, 2025 Labor Force Survey"
                {...register("title", { maxLength: { value: 255, message: "Keep it under 255 characters." } })} />
            </Field>
          </div>
          <div className="md:col-span-2">
            <Field label="Position" htmlFor="positionId" error={errors.positionId}
              hint="Not in the list? Type the name and choose Add.">
              <Controller name="positionId" control={control}
                rules={{ required: "Choose a position." }}
                render={({ field }) => <PositionCombobox id="positionId" invalid={!!errors.positionId} {...field} />} />
            </Field>
          </div>
          {/* side by side on every screen size: both fields are short */}
          <div className="grid grid-cols-2 gap-4 md:col-span-2">
            <Field label="Category" htmlFor="employmentCategory" hint="All contracts are Contractual.">
              <Input id="employmentCategory" value="Contractual" disabled readOnly />
            </Field>
            <Field label="Training hours (optional)" htmlFor="trainingHours" error={errors.trainingHours}>
              <Input id="trainingHours" type="number" min={0} inputMode="numeric"
                {...register("trainingHours", {
                  validate: (v) => v === "" || (Number.isInteger(Number(v)) && Number(v) >= 0) || "Enter whole hours, 0 or more.",
                })} />
            </Field>
          </div>
          <Field label="Start date" htmlFor="startDate" error={errors.startDate}>
            <Input id="startDate" type="date" aria-invalid={!!errors.startDate}
              {...register("startDate", { required: "Enter the start date." })} />
          </Field>
          <Field label="End date" htmlFor="endDate" error={errors.endDate}>
            <Input id="endDate" type="date" min={start || undefined} aria-invalid={!!errors.endDate}
              {...register("endDate", {
                required: "Enter the end date.",
                validate: (v) => !start || v >= start || "The end date can't be before the start date.",
              })} />
          </Field>

          <div className="md:col-span-2">
            <Field label="Survey(s) covered" htmlFor="surveys" error={errors.projects}
              hint="One or more projects. Saving adds this person to each one as a member.">
              <Controller name="projects" control={control}
                rules={{
                  validate: (list) =>
                    list.every((p) => numFor(p).trim() !== "") || "Enter the project employee no. for each survey.",
                }}
                render={({ field }) => (
                  <>
                    <SurveyPicker id="surveys" value={field.value} onChange={field.onChange} />
                    {field.value.length > 0 && (
                      <SurveyNumbers
                        projects={field.value}
                        numFor={numFor}
                        showMissing={!!errors.projects}
                        onChange={(id, num) =>
                          field.onChange(field.value.map((p) => (p.id === id ? { ...p, projectEmployeeNum: num } : p)))
                        }
                      />
                    )}
                  </>
                )} />
            </Field>
          </div>

          <Field label="Training start (optional)" htmlFor="trainingStart" error={errors.trainingStart}>
            <Input id="trainingStart" type="date" {...register("trainingStart")} />
          </Field>
          <Field label="Training end (optional)" htmlFor="trainingEnd" error={errors.trainingEnd}>
            <Input id="trainingEnd" type="date" min={trainingStart || undefined}
              {...register("trainingEnd", {
                validate: (v) => !v || !trainingStart || v >= trainingStart || "Training can't end before it starts.",
              })} />
          </Field>
          </fieldset>
        </form>

        <DialogFooter>
          <Button type="button" variant="outline" size="lg" onClick={() => onOpenChange(false)} disabled={save.isPending}>
            Cancel
          </Button>
          <Button type="submit" form="contract-form" size="lg" disabled={save.isPending || locked}>
            {save.isPending ? "Saving…" : contract ? "Save changes" : "Add contract"}
          </Button>
        </DialogFooter>
      </DialogContent>
    </Dialog>
  );
}

export default ContractFormDialog;

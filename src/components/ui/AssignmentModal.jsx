import { useId } from "react";
import { Controller, useForm, useWatch } from "react-hook-form";
import {
  Dialog,
  DialogContent,
  DialogDescription,
  DialogHeader,
  DialogTitle,
} from "@/components/ui/dialog";
import { Input } from "@/components/ui/input";
import { Label } from "@/components/ui/label";
import { Button } from "@/components/ui/button";
import EntityCombobox from "@/components/ui/EntityCombobox";
import { todayISO } from "@/utils/project";

function InfoCard({ label, title, sub }) {
  return (
    <div className="rounded-lg bg-muted px-4 py-3">
      {label && <p className="text-xs text-muted-foreground">{label}</p>}
      <p className="truncate text-sm font-semibold">{title}</p>
      <p className="truncate text-xs text-muted-foreground">{sub}</p>
    </div>
  );
}

function FieldError({ message }) {
  return message ? (
    <p className="text-xs text-red-600 dark:text-red-400">{message}</p>
  ) : null;
}

function AssignmentModal({
  title,
  submitLabel,
  picker,
  subject,
  initial = {},
  isPending = false,
  error = "",
  onSubmit,
  onClose,
}) {
  const uid = useId();

  const {
    register,
    control,
    handleSubmit,
    formState: { errors, isValid },
  } = useForm({
    mode: "onChange",
    defaultValues: {
      picked: null,
      projectEmployeeNum: initial.projectEmployeeNum ?? "",
      projectPosition: initial.projectPosition ?? "",
      startDate: initial.startDate ?? todayISO(),
      endDate: initial.endDate ?? "",
    },
  });

  const startDate = useWatch({ control, name: "startDate" });
  const picked = useWatch({ control, name: "picked" });
  const card = subject ?? picked;

  const submit = (values) => {
    onSubmit({
      picked: values.picked,
      projectEmployeeNum: values.projectEmployeeNum.trim(),
      projectPosition: values.projectPosition.trim(),
      startDate: values.startDate,
      endDate: values.endDate || null,
    });
  }

  return (
    <Dialog open onOpenChange={(open) => !open && onClose()}>
      <DialogContent className="gap-0 p-6 sm:max-w-xl sm:p-8">
        <form onSubmit={handleSubmit(submit)} className="space-y-6">
          <DialogHeader className="space-y-1.5 pb-1">
            <DialogTitle>{title}</DialogTitle>
            <DialogDescription>
              {picker?.hint ?? "Update the role and dates for this assignment."}
            </DialogDescription>
          </DialogHeader>

          {picker && (
            <div className="space-y-2.5">
              <Label htmlFor={`${uid}-picker`}>{picker.label}</Label>
              <Controller
                name="picked"
                control={control}
                rules={{ required: `Choose ${picker.label.toLowerCase()}.` }}
                render={({ field }) => (
                  <EntityCombobox
                    id={`${uid}-picker`}
                    picker={picker}
                    value={field.value}
                    onChange={field.onChange}
                  />
                )}
              />
            </div>
          )}

          {card && (
            <InfoCard
              label={picker ? `Selected ${picker.label}` : undefined}
              title={card.title}
              sub={card.sub}
            />
          )}

          {/* The project gives the member its own employee number, separate from their PSA one */}
          <div className="space-y-2.5">
            <Label htmlFor={`${uid}-empnum`}>Project Employee No.</Label>
            <Input
              id={`${uid}-empnum`}
              placeholder="Enter Project Employee ID"
              autoComplete="off"
              className="h-11"
              {...register("projectEmployeeNum", {
                validate: (v) => v.trim() !== "" || "Enter the member's project employee number.",
              })}
            />
            <FieldError message={errors.projectEmployeeNum?.message} />
          </div>

          <div className="space-y-2.5">
            <Label htmlFor={`${uid}-position`}>Project Position</Label>
            <Input
              id={`${uid}-position`}
              placeholder="e.g. Project Manager"
              className="h-11"
              {...register("projectPosition", {
                validate: (v) => v.trim() !== "" || "Enter the member's position.",
              })}
            />
            <FieldError message={errors.projectPosition?.message} />
          </div>

          <div className="grid grid-cols-2 gap-3">
            <div className="space-y-2.5">
              <Label htmlFor={`${uid}-start`}>Start Date</Label>
              <Input
                id={`${uid}-start`}
                type="date"
                className="h-11 dark:[color-scheme:dark]"
                {...register("startDate", {
                  required: "Enter a start date.",
                  deps: ["endDate"], // re-check the end date when the start changes
                })}
              />
              <FieldError message={errors.startDate?.message} />
            </div>

            <div className="space-y-2.5">
              <Label htmlFor={`${uid}-end`}>End Date (optional)</Label>
              <Input
                id={`${uid}-end`}
                type="date"
                min={startDate || undefined}
                className="h-11 dark:[color-scheme:dark]"
                {...register("endDate", {
                  validate: (v) =>
                    !v || !startDate || v >= startDate || "End date can't be before the start date.",
                })}
              />
              <FieldError message={errors.endDate?.message} />
            </div>
          </div>

          {error && <p className="text-sm text-red-600 dark:text-red-400">{error}</p>}

          <Button
            type="submit"
            disabled={!isValid || isPending}
            className="mt-2 h-11 w-full cursor-pointer"
          >
            {isPending ? "Saving…" : submitLabel}
          </Button>
        </form>
      </DialogContent>
    </Dialog>
  );
}

export default AssignmentModal;
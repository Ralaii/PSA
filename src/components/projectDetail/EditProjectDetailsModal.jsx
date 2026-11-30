import { useId } from "react";
import { useForm } from "react-hook-form";
import {
  Dialog,
  DialogContent,
  DialogDescription,
  DialogHeader,
  DialogTitle,
} from "@/components/ui/dialog";
import { Input } from "@/components/ui/input";
import { Textarea } from "@/components/ui/textarea";
import { Label } from "@/components/ui/label";
import { Button } from "@/components/ui/button";
import { STATUS_LABEL } from "@/config/projectStatus";
import { useUpdateProject } from "@/hooks/useProject";
import { formatDate } from "@/utils/format";

const selectCls =
  "h-11 w-full rounded-lg border border-input bg-transparent px-3 text-sm outline-none focus-visible:border-ring focus-visible:ring-3 focus-visible:ring-ring/50 dark:bg-input/30 dark:[color-scheme:dark]";

function ReadOnly({ label, value }) {
  return (
    <div className="rounded-lg bg-muted px-4 py-3">
      <p className="text-xs text-muted-foreground">{label}</p>
      <p className="truncate text-sm font-semibold">{value || "—"}</p>
    </div>
  );
}

function FieldError({ message }) {
  return message ? (
    <p className="text-xs text-red-600 dark:text-red-400">{message}</p>
  ) : null;
}

function EditProjectDetailsModal({ project, onClose }) {
  const uid = useId();
  const update = useUpdateProject(project.id);

  const {
    register,
    handleSubmit,
    watch,
    formState: { errors, isValid, isDirty },
  } = useForm({
    mode: "onChange",
    defaultValues: {
      status: project.status,
      startDate: project.startDate ?? "",
      endDate: project.endDate ?? "",
      description: project.description ?? "",
    },
  });

  const startDate = watch("startDate");

  const submit = (v) => {
    update.mutate(
      {
        status: v.status,
        startDate: v.startDate,
        endDate: v.endDate || null,
        description: v.description.trim(),
      },
      { onSuccess: onClose }
    );
  }

  return (
    <Dialog open onOpenChange={(open) => !open && onClose()}>
      <DialogContent className="gap-0 p-6 sm:max-w-xl sm:p-8">
        <form onSubmit={handleSubmit(submit)} className="min-w-0 space-y-6">
          <DialogHeader className="space-y-1.5 pb-1">
            <DialogTitle>Edit Project Details</DialogTitle>
            <DialogDescription>
              Update the status, dates and description of this project.
            </DialogDescription>
          </DialogHeader>

          <div className="grid grid-cols-2 gap-3">
            <ReadOnly label="Project No." value={project.projectNumber} />
            <ReadOnly label="Project Name" value={project.name} />
          </div>

          <div className="space-y-2.5">
            <Label htmlFor={`${uid}-status`}>Status</Label>
            <select
              id={`${uid}-status`}
              className={selectCls}
              {...register("status", { required: "Choose a status." })}
            >
              {Object.entries(STATUS_LABEL).map(([value, label]) => (
                <option key={value} value={value}>
                  {label}
                </option>
              ))}
            </select>
            <FieldError message={errors.status?.message} />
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
                  deps: ["endDate"],
                })}
              />
              <FieldError message={errors.startDate?.message} />
            </div>

            <div className="space-y-2.5">
              <Label htmlFor={`${uid}-end`}>End Date</Label>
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

          <div className="space-y-2.5">
            <Label htmlFor={`${uid}-desc`}>Description</Label>
            <Textarea
              id={`${uid}-desc`}
              rows={4}
              placeholder="What is this project about?"
              className="field-sizing-fixed max-h-48 w-full resize-none overflow-y-auto [overflow-wrap:anywhere]"
              {...register("description", {
                validate: (v) => v.trim() !== "" || "Enter a description.",
              })}
            />
            <FieldError message={errors.description?.message} />
          </div>

          {project.updatedAt && (
            <p className="text-xs text-muted-foreground">
              Last updated {formatDate(project.updatedAt.slice(0, 10))}
              {project.updatedBy ? ` by ${project.updatedBy}` : ""}
            </p>
          )}

          <Button
            type="submit"
            disabled={!isValid || !isDirty || update.isPending}
            className="mt-2 h-11 w-full cursor-pointer"
          >
            {update.isPending ? "Saving…" : "Save Changes"}
          </Button>
        </form>
      </DialogContent>
    </Dialog>
  );
}

export default EditProjectDetailsModal;
import { useForm, useWatch } from "react-hook-form";
import {
  Dialog, DialogContent, DialogDescription, DialogHeader, DialogTitle,
} from "@/components/ui/dialog";
import { Button } from "@/components/ui/button";
import { useUpdateProject } from "@/hooks/useProject";
import { formatDate } from "@/utils/format";
import { ProjectFormFields } from "../ui/ProjectFormFields";
import { findStatusItem } from "@/config/project/projectStatusPicker";

function EditProjectDetailsModal({ project, onClose }) {
  const update = useUpdateProject(project.id);

  const { register, control, handleSubmit, formState: { errors, isValid, isDirty } } = useForm({
    mode: "onChange",
    defaultValues: {
      status: findStatusItem(project.status),
      startDate: project.startDate ?? "",
      endDate: project.endDate ?? "",
      description: project.description ?? "",
    },
  });
  const startDate = useWatch({ control, name: "startDate" });

  const submit = (v) => {
    update.mutate(
      {
        status: v.status.id,
        startDate: v.startDate,
        endDate: v.endDate || null,
        description: v.description.trim(),
      },
      { onSuccess: onClose }
    );
  };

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

          <ProjectFormFields
            register={register}
            control={control}
            errors={errors}
            startDate={startDate}
            project={project}
          />

          {project.updatedAt && (
            <p className="text-xs text-muted-foreground">
              Last updated {formatDate(project.updatedAt.slice(0, 10))}
              {project.updatedBy ? ` by ${project.updatedBy}` : ""}
            </p>
          )}

          <Button type="submit" disabled={!isValid || !isDirty || update.isPending}
            className="mt-2 h-11 w-full cursor-pointer">
            {update.isPending ? "Saving…" : "Save Changes"}
          </Button>
        </form>
      </DialogContent>
    </Dialog>
  );
}

export default EditProjectDetailsModal;
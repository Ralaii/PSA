import { useForm, useWatch } from "react-hook-form";
import {
  Dialog, DialogContent, DialogDescription, DialogHeader, DialogTitle,
} from "@/components/ui/dialog";
import { Button } from "@/components/ui/button";
import { useCreateProject } from "@/hooks/useProject";
import { todayISO } from "@/utils/project";
import { ProjectFormFields } from "../ui/ProjectFormFields";
import { findStatusItem } from "@/config/project/projectStatusPicker";

function AddProjectModal({ onClose }) {
  const create = useCreateProject();

  const { register, control, handleSubmit, formState: { errors, isValid } } = useForm({
    mode: "onChange",
    defaultValues: {
      projectNumber: "",
      name: "",
      description: "",
      startDate: todayISO(),
      endDate: "",
      status: findStatusItem("PLANNING"),
    },
  });
  const startDate = useWatch({ control, name: "startDate" });

  const submit = (v) =>
    create.mutate(
      {
        projectNumber: v.projectNumber.trim(),
        name: v.name.trim(),
        description: v.description.trim(),
        startDate: v.startDate,
        endDate: v.endDate || null,
        status: v.status.id,
      },
      { onSuccess: onClose }
    );

  return (
    <Dialog open onOpenChange={(open) => !open && onClose()}>
      <DialogContent className="gap-0 p-6 sm:max-w-xl sm:p-8">
        <form onSubmit={handleSubmit(submit)} className="min-w-0 space-y-6">
          <DialogHeader className="space-y-1.5 pb-1">
            <DialogTitle>Add Project</DialogTitle>
            <DialogDescription>Enter the details of the new project.</DialogDescription>
          </DialogHeader>

          <ProjectFormFields
            register={register}
            control={control}
            errors={errors}
            startDate={startDate}
          />

          <Button type="submit" disabled={!isValid || create.isPending}
            className="mt-2 h-11 w-full cursor-pointer">
            {create.isPending ? "Saving…" : "Add Project"}
          </Button>
        </form>
      </DialogContent>
    </Dialog>
  );
}

export default AddProjectModal;
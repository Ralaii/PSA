import { useId } from "react";
import { useForm } from "react-hook-form";
import {
  Dialog, DialogContent, DialogDescription, DialogHeader, DialogTitle,
} from "@/components/ui/dialog";
import { Input } from "@/components/ui/input";
import { Label } from "@/components/ui/label";
import { Button } from "@/components/ui/button";
import { useCreateProject } from "@/hooks/useProject";
import { STATUS_TABS } from "@/config/projectStatus";
import { todayISO } from "@/utils/project";
import { ChevronDown } from "lucide-react";

const STATUS_OPTIONS = STATUS_TABS.filter((t) => t.value !== "ALL");
const DEFAULT_STATUS =
  STATUS_OPTIONS.find((s) => s.value === "PLANNING")?.value ?? STATUS_OPTIONS[0]?.value ?? "";

const FieldError = ({ message }) =>
  message ? <p className="text-xs text-red-600 dark:text-red-400">{message}</p> : null;

function AddProjectModal({ onClose }) {
  const uid = useId();
  const create = useCreateProject();

  const { register, handleSubmit, watch, formState: { errors, isValid } } = useForm({
    mode: "onChange",
    defaultValues: {
      projectNumber: "",
      name: "",
      description: "",
      startDate: todayISO(),
      endDate: "",
      status: DEFAULT_STATUS,
    },
  });
  const startDate = watch("startDate");

  const submit = (v) =>
    create.mutate(
      {
        projectNumber: v.projectNumber.trim(),
        name: v.name.trim(),
        description: v.description.trim() || null,
        startDate: v.startDate,
        endDate: v.endDate || null,
        status: v.status || null,
      },
      { onSuccess: onClose }
    );

  return (
    <Dialog open onOpenChange={(open) => !open && onClose()}>
      <DialogContent className="gap-0 p-6 sm:max-w-xl sm:p-8">
        <form onSubmit={handleSubmit(submit)} className="space-y-6">
          <DialogHeader className="space-y-1.5 pb-1">
            <DialogTitle>Add Project</DialogTitle>
            <DialogDescription>Enter the details of the new project.</DialogDescription>
          </DialogHeader>

          <div className="grid grid-cols-2 gap-3">
            <div className="space-y-2.5">
              <Label htmlFor={`${uid}-number`}>Project Number</Label>
              <Input id={`${uid}-number`} className="h-11" placeholder="e.g. PRJ-000"
                {...register("projectNumber", {
                  validate: (v) => v.trim() !== "" || "Enter a project number.",
                })} />
              <FieldError message={errors.projectNumber?.message} />
            </div>
            <div className="space-y-2.5">
              <Label htmlFor={`${uid}-name`}>Project Name</Label>
              <Input id={`${uid}-name`} className="h-11"
                {...register("name", {
                  validate: (v) => v.trim() !== "" || "Enter a project name.",
                })} />
              <FieldError message={errors.name?.message} />
            </div>
          </div>

          <div className="grid grid-cols-2 gap-3">
            <div className="space-y-2.5">
              <Label htmlFor={`${uid}-start`}>Start Date</Label>
              <Input id={`${uid}-start`} type="date" className="h-11 dark:[color-scheme:dark]"
                {...register("startDate", { required: "Enter a start date.", deps: ["endDate"] })} />
              <FieldError message={errors.startDate?.message} />
            </div>
            <div className="space-y-2.5">
              <Label htmlFor={`${uid}-end`}>End Date (optional)</Label>
              <Input id={`${uid}-end`} type="date" min={startDate || undefined}
                className="h-11 dark:[color-scheme:dark]"
                {...register("endDate", {
                  validate: (v) =>
                    !v || !startDate || v >= startDate || "End date can't be before the start date.",
                })} />
              <FieldError message={errors.endDate?.message} />
            </div>
          </div>

          <div className="space-y-2.5">
            <Label htmlFor={`${uid}-status`}>Project Status</Label>
            <div className="relative">
              <select
                id={`${uid}-status`}
                className="h-11 w-full appearance-none rounded-md border border-input bg-transparent pl-3 pr-10 text-sm outline-none transition focus-visible:border-ring focus-visible:ring-[3px] focus-visible:ring-ring/50 dark:bg-input/30 dark:[color-scheme:dark] dark:[&>option]:bg-zinc-900"
                {...register("status")}
              >
                {STATUS_OPTIONS.map((s) => (
                  <option key={s.value} value={s.value}>{s.label}</option>
                ))}
              </select>
              <ChevronDown className="pointer-events-none absolute right-3 top-1/2 size-4 -translate-y-1/2 text-muted-foreground" />
            </div>
          </div>

          <div className="space-y-2.5">
            <Label htmlFor={`${uid}-desc`}>Description</Label>
            <div className="relative"></div>
            <textarea id={`${uid}-desc`} rows={3}
              className="w-full rounded-md border border-input bg-transparent px-3 py-2 text-sm dark:bg-input/30"
              {...register("description", {
                validate: (v) => v.trim() !== "" || "Enter a project description",
              })} />
              <FieldError message={errors.description?.message}/>
          </div>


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
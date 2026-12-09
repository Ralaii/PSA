import { useId } from "react";
import {
  Dialog, DialogContent, DialogDescription, DialogHeader, DialogTitle,
} from "@/components/ui/dialog";
import { Input } from "@/components/ui/input";
import { Textarea } from "@/components/ui/textarea";
import { Button } from "@/components/ui/button";
import { todayISO } from "@/utils/project";
import { useCreateJobPosting } from "@/hooks/useJobPosting";
import { InputField } from "./InputField";
import { Controller, useForm, useWatch } from "react-hook-form";
import EntityCombobox from "@/components/ui/EntityCombobox";
import { useBranchOptions } from "@/hooks/useBranch";

const BRANCH_PICKER = {
  label: "Branch",
  placeholder: "Search branch name or location...",
  useSearch: useBranchOptions,
  local: true,
};

function AddJobPostingModal({ onClose }) {
  const uid = useId();
  const create = useCreateJobPosting();

  const { register, control, handleSubmit, formState: { errors, isValid } } = useForm({
    mode: "onChange",
    defaultValues: {
      title: "",
      positionName: "",
      branch: null,
      slots: 1,
      startDate: todayISO(),
      closesAt: "",
      requirements: "",
    },
  });
  const startDate = useWatch({ control, name: "startDate" });

  const submit = (v, status) =>
    create.mutate(
      {
        title: v.title.trim(),
        positionName: v.positionName.trim().replace(/\s+/g, " "),
        branchId: v.branch?.id,
        requirements: v.requirements.trim() || null,
        slots: Number(v.slots),
        startDate: v.startDate || null,
        closesAt: v.closesAt || null,
        status,
      },
      { onSuccess: onClose }
    );

  const busy = create.isPending;

  return (
    <Dialog open onOpenChange={(open) => !open && onClose()}>
      <DialogContent className="gap-0 p-6 sm:max-w-xl sm:p-8">
        {/* Enter key = Post now; "Save as draft" is a separate button */}
        <form onSubmit={handleSubmit((v) => submit(v, "POSTED"))} className="min-w-0 space-y-6">
          <DialogHeader className="space-y-1.5 pb-1">
            <DialogTitle>New Job Posting</DialogTitle>
            <DialogDescription>Enter the details of the opening.</DialogDescription>
          </DialogHeader>

          <InputField id={`${uid}-title`} label="Posting Title" error={errors.title?.message}>
            <Input id={`${uid}-title`} className="h-11" placeholder="e.g. Records Clerk"
              {...register("title", {
                validate: (v) => v.trim() !== "" || "Enter a posting title.",
                maxLength: { value: 255, message: "Title is too long." },
              })} />
          </InputField>

          <InputField id={`${uid}-position`} label="Position" error={errors.positionName?.message}>
            <Input id={`${uid}-position`} className="h-11" placeholder="e.g. Administrative Aide III"
              {...register("positionName", {
                validate: (v) => v.trim() !== "" || "Enter a position.",
                maxLength: { value: 255, message: "Position is too long." },
              })} />
          </InputField>

          <InputField id={`${uid}-branch`} label="Branch" error={errors.branch?.message}>
            <Controller
              name="branch"
              control={control}
              rules={{ required: "Choose a branch." }}
              render={({ field }) => (
                <EntityCombobox
                  id={`${uid}-branch`}
                  picker={BRANCH_PICKER}
                  value={field.value}
                  onChange={field.onChange}
                />
              )}
            />
          </InputField>

          <InputField id={`${uid}-slots`} label="Slots" error={errors.slots?.message}>
            <Input id={`${uid}-slots`} type="number" min={1} max={100} className="h-11"
              {...register("slots", {
                required: "Enter the number of slots.",
                min: { value: 1, message: "At least 1 slot." },
                max: { value: 100, message: "At most 100 slots." },
                validate: (v) => Number.isInteger(Number(v)) || "Use a whole number.",
              })} />
          </InputField>

          <div className="grid grid-cols-2 gap-3">
            <InputField id={`${uid}-start`} label="Start Date" error={errors.startDate?.message}>
              <Input id={`${uid}-start`} type="date" min={todayISO()}
                className="h-11 dark:[color-scheme:dark]"
                {...register("startDate", {
                  validate: (v) => !v || v >= todayISO() || "Start date can't be in the past.",
                  deps: ["closesAt"],
                })} />
            </InputField>

            <InputField id={`${uid}-closes`} label="Closing Date (optional)" error={errors.closesAt?.message}>
              <Input id={`${uid}-closes`} type="date" min={startDate || todayISO()}
                className="h-11 dark:[color-scheme:dark]"
                {...register("closesAt", {
                  validate: (v) =>
                    !v ||
                    (v >= todayISO() && (!startDate || v >= startDate)) ||
                    "Closing date can't be before the start date.",
                })} />
            </InputField>
          </div>

          <InputField id={`${uid}-req`} label="Requirements (optional)" error={errors.requirements?.message}>
            <Textarea id={`${uid}-req`} rows={4}
              className="field-sizing-fixed max-h-48 w-full resize-none overflow-y-auto [overflow-wrap:anywhere]"
              {...register("requirements", {
                maxLength: { value: 5000, message: "Requirements are too long." },
              })} />
          </InputField>

          {create.isError && (
            <p className="text-sm text-red-600 dark:text-red-400">
              {create.error?.response?.data?.message ?? "Something went wrong."}
            </p>
          )}

          <div className="mt-2 grid grid-cols-2 gap-3">
            <Button type="button" variant="outline" disabled={!isValid || busy}
              onClick={handleSubmit((v) => submit(v, "DRAFT"))}
              className="h-11 cursor-pointer">
              Save as draft
            </Button>
            <Button type="submit" disabled={!isValid || busy} className="h-11 cursor-pointer">
              {busy ? "Saving…" : "Post now"}
            </Button>
          </div>
        </form>
      </DialogContent>
    </Dialog>
  );
}

export default AddJobPostingModal;
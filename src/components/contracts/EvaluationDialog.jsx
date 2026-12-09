import { useEffect } from "react";
import { useForm, useWatch } from "react-hook-form";
import { Button } from "@/components/ui/button";
import {
  Dialog,
  DialogContent,
  DialogDescription,
  DialogFooter,
  DialogHeader,
  DialogTitle,
} from "@/components/ui/dialog";
import { Textarea } from "@/components/ui/textarea";
import { Field } from "@/components/employeeEdit/FormField";
import { useSaveEvaluation } from "@/hooks/useContracts";
import { period } from "./contractUtils";
import EvaluationHistory from "./EvaluationHistory";

/**
 * Supervisor remarks and the Unsatisfactory tag on one contract. A tag needs its reason,
 * which later warns whoever adds a new contract for this person. Staff only; every change is audited.
 */
function EvaluationDialog({ open, onOpenChange, employeeId, contract }) {
  const save = useSaveEvaluation(employeeId);
  const { register, control, handleSubmit, reset, formState: { errors } } = useForm({
    defaultValues: { remarks: "", unsatisfactory: false, unsatisfactoryReason: "" },
  });

  useEffect(() => {
    if (!open || !contract) return;
    reset({
      remarks: contract.remarks ?? "",
      unsatisfactory: !!contract.unsatisfactory,
      unsatisfactoryReason: contract.unsatisfactoryReason ?? "",
    });
  }, [open, contract, reset]);

  const flagged = useWatch({ control, name: "unsatisfactory" });

  const submit = handleSubmit(async (v) => {
    try {
      await save.mutateAsync({
        contractId: contract.id,
        body: {
          remarks: v.remarks.trim() || null,
          unsatisfactory: v.unsatisfactory,
          unsatisfactoryReason: v.unsatisfactory ? v.unsatisfactoryReason.trim() : null,
        },
      });
      onOpenChange(false);
    } catch {
      // the toast shows the server's message
    }
  });

  return (
    <Dialog open={open} onOpenChange={(o) => !save.isPending && onOpenChange(o)}>
      <DialogContent className="max-h-[90vh] overflow-y-auto sm:max-w-lg">
        <DialogHeader>
          <DialogTitle>Remarks</DialogTitle>
          <DialogDescription>
            {contract ? `${contract.title || contract.positionName} · ${period(contract.startDate, contract.endDate)}` : ""}
            {" "}Only staff see these; they never appear on the COE or in reports.
          </DialogDescription>
        </DialogHeader>

        <form id="evaluation-form" onSubmit={submit} noValidate className="space-y-4">
          <Field label="Supervisor remarks (optional)" htmlFor="remarks" error={errors.remarks}>
            <Textarea id="remarks" rows={4}
              {...register("remarks", { maxLength: { value: 5000, message: "Keep the remarks under 5,000 characters." } })} />
          </Field>

          <label className="flex cursor-pointer items-start gap-3 rounded-lg border border-zinc-200 p-3 dark:border-zinc-800">
            <input type="checkbox" className="mt-0.5 size-4 cursor-pointer accent-red-600" {...register("unsatisfactory")} />
            <span>
              <span className="block text-sm font-medium">Tag as Unsatisfactory</span>
              <span className="block text-xs text-muted-foreground">
                Anyone adding a new contract for this person will see a warning with the reason.
              </span>
            </span>
          </label>

          {flagged && (
            <Field label="Reason" htmlFor="unsatisfactoryReason" error={errors.unsatisfactoryReason}>
              <Textarea id="unsatisfactoryReason" rows={3} aria-invalid={!!errors.unsatisfactoryReason}
                placeholder="e.g. Repeated absences during field work"
                {...register("unsatisfactoryReason", {
                  validate: (v, all) => !all.unsatisfactory || v.trim().length > 0 || "Give the reason for the tag.",
                  maxLength: { value: 2000, message: "Keep the reason under 2,000 characters." },
                })} />
            </Field>
          )}
        </form>

        {open && contract && <EvaluationHistory employeeId={employeeId} contractId={contract.id} />}

        <DialogFooter>
          <Button type="button" variant="outline" size="lg" onClick={() => onOpenChange(false)} disabled={save.isPending}>
            Cancel
          </Button>
          <Button type="submit" form="evaluation-form" size="lg" disabled={save.isPending}>
            {save.isPending ? "Saving…" : "Save"}
          </Button>
        </DialogFooter>
      </DialogContent>
    </Dialog>
  );
}

export default EvaluationDialog;

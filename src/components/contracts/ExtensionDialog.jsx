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
import { Input } from "@/components/ui/input";
import { Field } from "@/components/employeeEdit/FormField";
import { useSaveExtension } from "@/hooks/useContracts";
import { formatDate } from "@/lib/format";
import { addDays } from "./contractUtils";

/**
 * Add an extension to `contract` (it moves the end date), or edit `extension`.
 * `after` is the date the extension must start after: the contract's current end.
 */
function ExtensionDialog({ open, onOpenChange, employeeId, contract, extension, after }) {
  const save = useSaveExtension(employeeId);
  const { register, control, handleSubmit, reset, formState: { errors } } = useForm({
    defaultValues: { startDate: "", endDate: "" },
  });

  useEffect(() => {
    if (!open) return;
    reset(extension
      ? { startDate: extension.startDate, endDate: extension.endDate ?? "" }
      : { startDate: after ? addDays(after, 1) : "", endDate: "" });
  }, [open, extension, after, reset]);

  const start = useWatch({ control, name: "startDate" });

  const submit = handleSubmit(async (v) => {
    try {
      await save.mutateAsync({
        contractId: contract?.id,
        extensionId: extension?.id,
        body: { startDate: v.startDate, endDate: v.endDate },
      });
      onOpenChange(false);
    } catch {
      // the toast shows the server's message
    }
  });

  return (
    <Dialog open={open} onOpenChange={(o) => !save.isPending && onOpenChange(o)}>
      <DialogContent className="sm:max-w-md">
        <DialogHeader>
          <DialogTitle>{extension ? "Edit extension" : "Add extension"}</DialogTitle>
          <DialogDescription>
            {after
              ? `The contract currently ends ${formatDate(after)}; the extension starts after that.`
              : "An extension moves the contract's end date."}
          </DialogDescription>
        </DialogHeader>

        <form id="extension-form" onSubmit={submit} noValidate className="grid gap-4 sm:grid-cols-2">
          <Field label="Start date" htmlFor="extStart" error={errors.startDate}>
            <Input id="extStart" type="date" min={after ? addDays(after, 1) : undefined} aria-invalid={!!errors.startDate}
              {...register("startDate", {
                required: "Enter the start date.",
                validate: (v) => !after || v > after || "It must start after the contract ends.",
              })} />
          </Field>
          <Field label="New end date" htmlFor="extEnd" error={errors.endDate}>
            <Input id="extEnd" type="date" min={start || undefined} aria-invalid={!!errors.endDate}
              {...register("endDate", {
                required: "Enter the new end date.",
                validate: (v) => !start || v >= start || "The end date can't be before the start date.",
              })} />
          </Field>
        </form>

        <DialogFooter>
          <Button type="button" variant="outline" size="lg" onClick={() => onOpenChange(false)} disabled={save.isPending}>
            Cancel
          </Button>
          <Button type="submit" form="extension-form" size="lg" disabled={save.isPending}>
            {save.isPending ? "Saving…" : extension ? "Save changes" : "Add extension"}
          </Button>
        </DialogFooter>
      </DialogContent>
    </Dialog>
  );
}

export default ExtensionDialog;

import { useState } from "react";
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
import { Textarea } from "@/components/ui/textarea";
import { FormSelect } from "@/components/ui/FormSelect";
import { Field } from "@/components/employeeEdit/FormField";
import { useLogCoeRequest } from "@/hooks/useHr";
import { todayISO } from "@/utils/project";

const CHANNELS = [
  { value: "WALK_IN", label: "Walk-in" },
  { value: "EMAIL", label: "Email" },
];

// Remounted each time the dialog opens, so it starts from a clean form.
function LogForm({ employeeNumber, coe, onDone, onCancel }) {
  const { referenceNumber, coeNumber } = coe;
  const log = useLogCoeRequest(employeeNumber);
  const today = todayISO();
  const [channel, setChannel] = useState("WALK_IN");
  const [purpose, setPurpose] = useState("");
  const [requestedOn, setRequestedOn] = useState(today);
  const [problem, setProblem] = useState("");

  const submit = async (e) => {
    e.preventDefault();
    if (!requestedOn) return setProblem("Enter the date it was requested.");
    if (requestedOn > today) return setProblem("The date requested can't be in the future.");
    setProblem("");
    try {
      // the preview inputs go along, so the COE saved with the entry is the one on screen
      await log.mutateAsync({
        ...coe,
        channel,
        purpose: purpose.trim() || null,
        requestedOn,
      });
      onDone();
    } catch (err) {
      setProblem(err?.data?.message ?? "");
    }
  };

  return (
    <>
      <form id="log-coe-request-form" onSubmit={submit} noValidate className="space-y-4">
        <div className="grid grid-cols-2 gap-3 rounded-lg border border-zinc-200 px-3 py-2 text-sm dark:border-zinc-800">
          <div>
            <p className="text-xs text-muted-foreground">Reference no.</p>
            <p className="font-mono">{referenceNumber}</p>
          </div>
          <div>
            <p className="text-xs text-muted-foreground">COE no.</p>
            <p className="font-mono">{coeNumber}</p>
          </div>
        </div>

        <div className="grid grid-cols-2 gap-4">
          <Field label="Requested via" htmlFor="coeChannel">
            <FormSelect id="coeChannel" value={channel} onChange={setChannel} options={CHANNELS} />
          </Field>
          <Field label="Date requested" htmlFor="coeRequestedOn">
            <Input id="coeRequestedOn" type="date" max={today} value={requestedOn}
              onChange={(e) => { setRequestedOn(e.target.value); setProblem(""); }} />
          </Field>
        </div>

        <Field label="Purpose (optional)" htmlFor="coePurpose" hint="e.g. bank loan, visa application"
          error={problem ? { message: problem } : null}>
          <Textarea id="coePurpose" rows={2} maxLength={200} value={purpose}
            onChange={(e) => setPurpose(e.target.value)} />
        </Field>
      </form>

      <DialogFooter>
        <Button type="button" variant="outline" size="lg" onClick={onCancel} disabled={log.isPending}>Cancel</Button>
        <Button type="submit" form="log-coe-request-form" size="lg" disabled={log.isPending}>
          {log.isPending ? "Logging…" : "Log request"}
        </Button>
      </DialogFooter>
    </>
  );
}

/**
 * Records that someone actually asked for this COE (walk-in or email), and saves the COE PDF as
 * previewed so it can be opened later. Previews are not logged; they only show in the audit log.
 * `coe` is the preview body: referenceNumber, coeNumber, startDate, endDate, footerLogoId, nameInitial.
 */
function LogCoeRequestDialog({ open, onOpenChange, employeeNumber, coe }) {
  return (
    <Dialog open={open} onOpenChange={onOpenChange}>
      <DialogContent className="sm:max-w-md">
        <DialogHeader>
          <DialogTitle>Log COE request</DialogTitle>
          <DialogDescription>Record that someone asked for this COE. The COE as previewed is saved with it.</DialogDescription>
        </DialogHeader>
        {open && (
          <LogForm
            employeeNumber={employeeNumber}
            coe={coe}
            onDone={() => onOpenChange(false)}
            onCancel={() => onOpenChange(false)}
          />
        )}
      </DialogContent>
    </Dialog>
  );
}

export default LogCoeRequestDialog;

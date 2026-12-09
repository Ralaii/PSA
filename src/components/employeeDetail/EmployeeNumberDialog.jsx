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
import { Field } from "@/components/employeeEdit/FormField";
import { useChangeEmployeeNumber, useEmployeeNumberHistory, useNextEmployeeNumber } from "@/hooks/useEmployees";
import { formatDate } from "@/lib/format";

function NumberForm({ employee, onDone, onCancel }) {
  const change = useChangeEmployeeNumber(employee.id);
  const next = useNextEmployeeNumber(employee.hireDate);
  const history = useEmployeeNumberHistory(employee.id);
  const [value, setValue] = useState("");
  const [problem, setProblem] = useState("");

  const submit = async (e) => {
    e.preventDefault();
    const number = value.trim();
    if (!number) return setProblem("Enter the new employee number.");
    if (number === employee.employeeNumber) return setProblem("That is already this employee's number.");
    setProblem("");
    try {
      await change.mutateAsync(number);
      onDone();
    } catch (err) {
      setProblem(err?.data?.message ?? "");
    }
  };

  const rows = history.data ?? [];

  return (
    <>
      <form id="employee-number-form" onSubmit={submit} noValidate className="space-y-4">
        <div className="text-sm">
          <span className="text-muted-foreground">Current number: </span>
          <span className="font-mono font-medium">{employee.employeeNumber}</span>
        </div>

        <Field label="New employee number" htmlFor="newEmployeeNumber" error={problem ? { message: problem } : null}
          hint="The current number is kept in the history below.">
          <div className="flex gap-2">
            <Input id="newEmployeeNumber" value={value} autoFocus aria-invalid={!!problem}
              onChange={(e) => { setValue(e.target.value); setProblem(""); }} />
            <Button type="button" variant="outline" className="h-auto shrink-0" disabled={!next.data}
              onClick={() => { setValue(next.data); setProblem(""); }}>
              Use {next.data ?? "next SR number"}
            </Button>
          </div>
        </Field>
      </form>

      <div>
        <p className="mb-2 text-xs text-muted-foreground">Number history</p>
        {history.isPending ? (
          <p className="text-sm text-muted-foreground">Loading…</p>
        ) : rows.length === 0 ? (
          <p className="text-sm text-muted-foreground">This number has never been changed.</p>
        ) : (
          <ul className="max-h-48 divide-y divide-zinc-100 overflow-y-auto rounded-lg border border-zinc-200 text-sm dark:divide-zinc-800 dark:border-zinc-800">
            {rows.map((h, i) => (
              <li key={i} className="px-3 py-2">
                <p className="font-mono">
                  {h.oldNumber} <span className="text-muted-foreground">→</span> {h.newNumber}
                </p>
                <p className="text-xs text-muted-foreground">
                  {h.yearHired ? `Hired ${h.yearHired} · ` : ""}Changed {formatDate(h.changedAt)}
                  {h.changedBy ? ` by ${h.changedBy}` : ""}
                </p>
              </li>
            ))}
          </ul>
        )}
      </div>

      <DialogFooter>
        <Button type="button" variant="outline" size="lg" onClick={onCancel} disabled={change.isPending}>Cancel</Button>
        <Button type="submit" form="employee-number-form" size="lg" disabled={change.isPending}>
          {change.isPending ? "Saving…" : "Change number"}
        </Button>
      </DialogFooter>
    </>
  );
}

/** Change an employee's number; the old one goes into the history with the year hired. */
function EmployeeNumberDialog({ open, onOpenChange, employee }) {
  return (
    <Dialog open={open} onOpenChange={onOpenChange}>
      <DialogContent className="sm:max-w-lg">
        <DialogHeader>
          <DialogTitle>Change employee number</DialogTitle>
          <DialogDescription>{employee?.name}</DialogDescription>
        </DialogHeader>
        {open && employee && (
          <NumberForm employee={employee} onDone={() => onOpenChange(false)} onCancel={() => onOpenChange(false)} />
        )}
      </DialogContent>
    </Dialog>
  );
}

export default EmployeeNumberDialog;

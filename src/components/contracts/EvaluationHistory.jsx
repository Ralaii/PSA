import { useEvaluationHistory } from "@/hooks/useContracts";
import { formatDate } from "@/lib/format";

/**
 * Every save of a contract's remarks and Unsatisfactory tag, newest first, with who saved it.
 * HR and Admins both see it (the audit log is Admins only).
 */
function EvaluationHistory({ employeeId, contractId }) {
  const { data, isPending, isError } = useEvaluationHistory(employeeId, contractId);
  const rows = data ?? [];

  return (
    <div>
      <p className="mb-2 text-xs text-muted-foreground">History</p>
      {isPending ? (
        <p className="text-sm text-muted-foreground">Loading…</p>
      ) : isError ? (
        <p className="text-sm text-destructive">Couldn&apos;t load the history.</p>
      ) : rows.length === 0 ? (
        <p className="text-sm text-muted-foreground">No remarks or tags saved yet.</p>
      ) : (
        <ol className="max-h-56 divide-y divide-zinc-100 overflow-y-auto rounded-lg border border-zinc-200 text-sm dark:divide-zinc-800 dark:border-zinc-800">
          {rows.map((h, i) => (
            <li key={i} className="space-y-0.5 px-3 py-2">
              <p className="text-xs text-muted-foreground">
                {formatDate(h.changedAt)}{h.changedBy ? ` · ${h.changedBy}` : ""}
              </p>
              {h.unsatisfactory ? (
                <p className="text-red-700 dark:text-red-300">Tagged Unsatisfactory: {h.unsatisfactoryReason}</p>
              ) : (
                <p className="text-muted-foreground">Not tagged</p>
              )}
              {h.remarks && <p className="whitespace-pre-line">{h.remarks}</p>}
            </li>
          ))}
        </ol>
      )}
    </div>
  );
}

export default EvaluationHistory;

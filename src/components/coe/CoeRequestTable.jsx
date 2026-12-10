import { useState } from "react";
import { Link } from "react-router";
import { Trash2 } from "lucide-react";
import ConfirmDialog from "@/components/ui/ConfirmDialog";
import { useDeleteCoeRequest } from "@/hooks/useHr";
import { formatDate } from "@/lib/format";

const CHANNEL_LABEL = { WALK_IN: "Walk-in", EMAIL: "Email" };
const CHANNEL_CLS = {
  WALK_IN: "bg-zinc-100 text-zinc-700 dark:bg-zinc-800 dark:text-zinc-300",
  EMAIL: "bg-blue-50 text-blue-700 dark:bg-blue-500/15 dark:text-blue-300",
};

const th = "px-4 py-2.5 text-left text-xs font-semibold uppercase tracking-wide text-zinc-500 dark:text-zinc-400";
const td = "px-4 py-3 align-top";

/**
 * Logged COE requests as a table, newest first. `showEmployee` adds a column linking to the
 * person (for the log across all employees). Remove is only for an entry logged by mistake.
 */
function CoeRequestTable({ rows, showEmployee = false, dimmed = false }) {
  const remove = useDeleteCoeRequest();
  // The row stays set while the dialog fades out, so its text doesn't blank and a late
  // click can't act on nothing; `confirmOpen` alone opens and closes the dialog.
  const [toDelete, setToDelete] = useState(null);
  const [confirmOpen, setConfirmOpen] = useState(false);

  const askDelete = (row) => {
    setToDelete(row);
    setConfirmOpen(true);
  };
  const confirmDelete = () => {
    if (!confirmOpen || !toDelete || remove.isPending) return;
    remove.mutate(toDelete.id, { onSuccess: () => setConfirmOpen(false) });
  };

  return (
    <>
      <div className={`overflow-x-auto transition-opacity ${dimmed ? "opacity-60" : ""}`}>
        <table className={`w-full text-sm ${showEmployee ? "min-w-[56rem]" : "min-w-[44rem]"}`}>
          <thead className="border-b border-zinc-200 dark:border-zinc-800">
            <tr>
              <th className={th}>Date received</th>
              {showEmployee && <th className={th}>Employee</th>}
              <th className={th}>Channel</th>
              <th className={th}>Purpose</th>
              <th className={th}>Reference no.</th>
              <th className={th}>COE no.</th>
              <th className={th}>Logged by</th>
              <th className={th}><span className="sr-only">Actions</span></th>
            </tr>
          </thead>
          <tbody className="divide-y divide-zinc-100 dark:divide-zinc-800">
            {rows.map((r) => (
              <tr key={r.id} className="transition-colors hover:bg-hover dark:hover:bg-zinc-800/40">
                <td className={`${td} whitespace-nowrap font-medium`}>{formatDate(r.requestedOn)}</td>
                {showEmployee && (
                  <td className={td}>
                    <Link
                      to={`/employee/${r.employeeId}?tab=coe-requests`}
                      className="font-medium text-zinc-900 hover:underline dark:text-zinc-100"
                    >
                      {r.employeeName || r.employeeNumber}
                    </Link>
                    <p className="font-mono text-xs text-zinc-500 dark:text-zinc-400">{r.employeeNumber}</p>
                  </td>
                )}
                <td className={td}>
                  <span className={`inline-block whitespace-nowrap rounded-full px-2 py-0.5 text-xs font-medium ${CHANNEL_CLS[r.channel] ?? CHANNEL_CLS.WALK_IN}`}>
                    {CHANNEL_LABEL[r.channel] ?? r.channel}
                  </span>
                </td>
                <td className={`${td} text-zinc-600 dark:text-zinc-300`}>{r.purpose || "—"}</td>
                <td className={`${td} whitespace-nowrap font-mono text-xs`}>{r.referenceNumber}</td>
                <td className={`${td} whitespace-nowrap font-mono text-xs`}>{r.coeNumber}</td>
                <td className={`${td} text-zinc-600 dark:text-zinc-300`}>{r.loggedBy || "—"}</td>
                <td className={`${td} text-right`}>
                  <button
                    type="button"
                    onClick={() => askDelete(r)}
                    aria-label={`Remove the log entry for COE ${r.coeNumber}`}
                    title="Remove (logged by mistake)"
                    className="cursor-pointer rounded p-1 text-muted-foreground hover:bg-hover hover:text-red-600"
                  >
                    <Trash2 className="size-4" />
                  </button>
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>

      <ConfirmDialog
        open={confirmOpen}
        onOpenChange={setConfirmOpen}
        title="Remove this log entry?"
        description={toDelete ? `COE ${toDelete.coeNumber} will be removed from the request log. Use this only for an entry logged by mistake.` : ""}
        confirmLabel="Remove"
        destructive
        loading={remove.isPending}
        onConfirm={confirmDelete}
      />
    </>
  );
}

export default CoeRequestTable;

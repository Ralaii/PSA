import { useState } from "react";
import { Link } from "react-router";
import { FileText, RotateCcw, Trash2 } from "lucide-react";
import ConfirmDialog from "@/components/ui/ConfirmDialog";
import { useDeleteCoeRequest, useRestoreCoeRequest } from "@/hooks/useHr";
import { formatDate } from "@/lib/format";
import CoeRequestPdfDialog from "./CoeRequestPdfDialog";

const CHANNEL_LABEL = { WALK_IN: "Walk-in", EMAIL: "Email" };
const CHANNEL_CLS = {
  WALK_IN: "bg-zinc-100 text-zinc-700 dark:bg-zinc-800 dark:text-zinc-300",
  EMAIL: "bg-blue-50 text-blue-700 dark:bg-blue-500/15 dark:text-blue-300",
};

const th = "px-4 py-2.5 text-left text-xs font-semibold uppercase tracking-wide text-zinc-500 dark:text-zinc-400";
const td = "px-4 py-3 align-top";
const iconBtn = "cursor-pointer rounded p-1 text-muted-foreground hover:bg-hover";

/**
 * Logged COE requests as a table, newest first. `showEmployee` adds a column linking to the person
 * (for the log across all employees). Each row opens the COE saved when it was logged.
 * - default: Delete (hides it; it can be restored from the deleted list)
 * - `deleted`: rows are deleted entries, with who deleted them and Restore
 * - `readOnly`: view only (Files › COE)
 */
function CoeRequestTable({ rows, showEmployee = false, dimmed = false, deleted = false, readOnly = false }) {
  const remove = useDeleteCoeRequest();
  const restore = useRestoreCoeRequest();
  // The row stays set while the dialog fades out, so its text doesn't blank and a late
  // click can't act on nothing; `confirmOpen` alone opens and closes the dialog.
  const [toDelete, setToDelete] = useState(null);
  const [confirmOpen, setConfirmOpen] = useState(false);
  const [viewing, setViewing] = useState(null);
  const [viewOpen, setViewOpen] = useState(false);

  const askDelete = (row) => {
    setToDelete(row);
    setConfirmOpen(true);
  };
  const confirmDelete = () => {
    if (!confirmOpen || !toDelete || remove.isPending) return;
    remove.mutate(toDelete.id, { onSuccess: () => setConfirmOpen(false) });
  };
  const view = (row) => {
    setViewing(row);
    setViewOpen(true);
  };

  return (
    <>
      <div className={`overflow-x-auto transition-opacity ${dimmed ? "opacity-60" : ""}`}>
        <table className={`w-full text-sm ${showEmployee ? "min-w-[60rem]" : "min-w-[48rem]"}`}>
          <thead className="border-b border-zinc-200 dark:border-zinc-800">
            <tr>
              <th className={th}>Date received</th>
              {showEmployee && <th className={th}>Employee</th>}
              <th className={th}>Channel</th>
              <th className={th}>Purpose</th>
              <th className={th}>Reference no.</th>
              <th className={th}>COE no.</th>
              <th className={th}>{deleted ? "Deleted" : "Logged by"}</th>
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
                <td className={`${td} text-zinc-600 dark:text-zinc-300`}>
                  {deleted ? (
                    <>
                      <p className="whitespace-nowrap">{formatDate(r.deletedAt)}</p>
                      {r.deletedBy && <p className="text-xs text-zinc-500 dark:text-zinc-400">by {r.deletedBy}</p>}
                    </>
                  ) : (
                    r.loggedBy || "—"
                  )}
                </td>
                <td className={`${td} text-right`}>
                  <div className="flex items-center justify-end gap-1">
                    {r.hasPdf ? (
                      <button
                        type="button"
                        onClick={() => view(r)}
                        className="inline-flex cursor-pointer items-center gap-1 whitespace-nowrap rounded px-2 py-1 text-xs font-medium text-blue-700 hover:bg-hover dark:text-blue-300"
                      >
                        <FileText className="size-3.5" /> View COE
                      </button>
                    ) : (
                      <span className="whitespace-nowrap px-2 text-xs text-muted-foreground"
                        title="Logged before COE files were saved">
                        No file saved
                      </span>
                    )}
                    {!readOnly && deleted && (
                      <button
                        type="button"
                        onClick={() => restore.mutate(r.id)}
                        disabled={restore.isPending}
                        aria-label={`Restore the log entry for COE ${r.coeNumber}`}
                        title="Restore"
                        className={`${iconBtn} hover:text-blue-700 disabled:opacity-50`}
                      >
                        <RotateCcw className="size-4" />
                      </button>
                    )}
                    {!readOnly && !deleted && (
                      <button
                        type="button"
                        onClick={() => askDelete(r)}
                        aria-label={`Delete the log entry for COE ${r.coeNumber}`}
                        title="Delete (logged by mistake)"
                        className={`${iconBtn} hover:text-red-600`}
                      >
                        <Trash2 className="size-4" />
                      </button>
                    )}
                  </div>
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>

      <CoeRequestPdfDialog row={viewing} open={viewOpen} onOpenChange={setViewOpen} />

      <ConfirmDialog
        open={confirmOpen}
        onOpenChange={setConfirmOpen}
        title="Delete this log entry?"
        description={toDelete
          ? `COE ${toDelete.coeNumber} will be hidden from the request log. Use this for an entry logged by mistake; you can restore it from Employee › COE Request Log › Deleted.`
          : ""}
        confirmLabel="Delete"
        destructive
        loading={remove.isPending}
        onConfirm={confirmDelete}
      />
    </>
  );
}

export default CoeRequestTable;

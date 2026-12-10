import { useState } from "react";
import { FileText, Trash2 } from "lucide-react";
import ConfirmDialog from "@/components/ui/ConfirmDialog";
import { useCoeRequests, useDeleteCoeRequest } from "@/hooks/useHr";
import { formatDate } from "@/lib/format";
import CoeRequestPdfDialog from "./CoeRequestPdfDialog";

const CHANNEL_LABEL = { WALK_IN: "Walk-in", EMAIL: "Email" };

/** COEs this person asked for, newest first. HR and Admins both see it. */
function CoeRequestLog({ employeeNumber }) {
  const { data, isPending, isError } = useCoeRequests(employeeNumber);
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
  const [viewing, setViewing] = useState(null);
  const [viewOpen, setViewOpen] = useState(false);
  const rows = data ?? [];

  return (
    <div className="mt-5">
      <p className="mb-2 text-xs font-medium text-muted-foreground">Request log</p>
      {isPending ? (
        <p className="text-sm text-muted-foreground">Loading…</p>
      ) : isError ? (
        <p className="text-sm text-destructive">Couldn&apos;t load the request log.</p>
      ) : rows.length === 0 ? (
        <p className="text-sm text-muted-foreground">No COE requests logged yet.</p>
      ) : (
        <ol className="max-h-64 divide-y divide-zinc-100 overflow-y-auto rounded-lg border border-zinc-200 text-sm dark:divide-zinc-800 dark:border-zinc-800">
          {rows.map((r) => (
            <li key={r.id} className="flex items-start gap-2 px-3 py-2">
              <div className="min-w-0 flex-1 space-y-0.5">
                <p>
                  <span className="font-medium">{formatDate(r.requestedOn)}</span>
                  <span className="text-muted-foreground"> · {CHANNEL_LABEL[r.channel] ?? r.channel}</span>
                </p>
                <p className="font-mono text-xs">Ref {r.referenceNumber} · COE {r.coeNumber}</p>
                {r.purpose && <p className="text-muted-foreground">{r.purpose}</p>}
                {r.loggedBy && <p className="text-xs text-muted-foreground">Logged by {r.loggedBy}</p>}
                {r.hasPdf && (
                  <button
                    type="button"
                    onClick={() => { setViewing(r); setViewOpen(true); }}
                    className="inline-flex cursor-pointer items-center gap-1 text-xs font-medium text-blue-700 hover:underline dark:text-blue-300"
                  >
                    <FileText className="size-3.5" /> View COE
                  </button>
                )}
              </div>
              <button
                type="button"
                onClick={() => askDelete(r)}
                aria-label={`Delete the log entry for COE ${r.coeNumber}`}
                className="cursor-pointer rounded p-1 text-muted-foreground hover:bg-hover hover:text-red-600"
              >
                <Trash2 className="size-4" />
              </button>
            </li>
          ))}
        </ol>
      )}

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
      <CoeRequestPdfDialog row={viewing} open={viewOpen} onOpenChange={setViewOpen} />
    </div>
  );
}

export default CoeRequestLog;

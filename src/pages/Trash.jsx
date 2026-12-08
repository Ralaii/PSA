import { useState } from "react";
import { BsChevronLeft, BsChevronRight } from "react-icons/bs";
import { Info, RotateCcw, Search, Trash2, X } from "lucide-react";
import { Toolbar, ToolButton } from "@/components/ui/Toolbar";
import ActionButton from "@/components/ui/ActionButton";
import { Button } from "@/components/ui/button";
import {
  Dialog,
  DialogContent,
  DialogDescription,
  DialogFooter,
  DialogHeader,
  DialogTitle,
} from "@/components/ui/dialog";
import TrashTable from "@/components/trash/TrashTable";
import { useSelection } from "@/hooks/useSelection";
import { useDebounced } from "@/hooks/useDebounced";
import { DEBOUNCE } from "@/config/debounce";
import {
  TRASH_RETENTION_DAYS,
  fileCount,
  useEmptyTrash,
  usePurgeDocuments,
  useRestoreDocuments,
  useTrashedDocuments,
} from "@/hooks/useTrash";
import { trashService } from "@/services/trashService";
import { toast } from "sonner";
import { errorMessage } from "@/utils/apiError";

const PAGE_SIZE = 25;

/** What "Delete forever" applies to: some files, or the whole Trash. */
function PurgeDialog({ target, total, pending, onConfirm, onCancel }) {
  const all = target?.kind === "all";
  const n = all ? total : target?.docs.length ?? 0;
  const title = all
    ? "Empty the Trash?"
    : n === 1
      ? `Delete “${target.docs[0].fileName}” forever?`
      : `Delete ${fileCount(n)} forever?`;

  return (
    <Dialog open={!!target} onOpenChange={(open) => !open && !pending && onCancel()}>
      <DialogContent showCloseButton={false}>
        <DialogHeader>
          <DialogTitle>{title}</DialogTitle>
          <DialogDescription>
            {all ? `All ${fileCount(n)} in the Trash` : n === 1 ? "The file" : "These files"} will be
            deleted for good, including the stored PDF. This can&apos;t be undone.
          </DialogDescription>
        </DialogHeader>
        <DialogFooter>
          <Button variant="outline" size="lg" onClick={onCancel} disabled={pending}>Cancel</Button>
          <Button variant="destructive" size="lg" onClick={onConfirm} disabled={pending}>
            {pending ? "Deleting…" : all ? "Empty Trash" : "Delete forever"}
          </Button>
        </DialogFooter>
      </DialogContent>
    </Dialog>
  );
}

function Trash() {
  const [q, setQ] = useState("");
  const [page, setPage] = useState(0);
  const [purgeTarget, setPurgeTarget] = useState(null); // { kind: "docs", docs } | { kind: "all" }
  const selection = useSelection();

  const search = useDebounced(q.trim(), DEBOUNCE.search);
  const { data, isPending, isError, isPlaceholderData } = useTrashedDocuments({ q: search, page, size: PAGE_SIZE });
  const restore = useRestoreDocuments();
  const purge = usePurgeDocuments();
  const empty = useEmptyTrash();
  const busy = restore.isPending || purge.isPending || empty.isPending;

  const docs = data?.content ?? [];
  const total = data?.totalElements ?? 0;
  const start = total ? page * PAGE_SIZE + 1 : 0;
  const end = Math.min((page + 1) * PAGE_SIZE, total);

  // selection is per page: picking rows on page 2 shouldn't act on hidden rows from page 1
  const goTo = (p) => { setPage(p); selection.clear(); };
  const onSearch = (value) => { setQ(value); setPage(0); selection.clear(); };

  const selectedDocs = docs.filter((d) => selection.selected.has(d.id));

  // after the last row of a page goes away, step back a page
  const afterRemoving = (n) => {
    selection.clear();
    if (n >= docs.length && page > 0) setPage((p) => p - 1);
  };

  const doRestore = async (list) => {
    try {
      await restore.mutateAsync(list.map((d) => d.id));
      afterRemoving(list.length);
    } catch { /* toast */ }
  };

  const confirmPurge = async () => {
    try {
      if (purgeTarget.kind === "all") {
        await empty.mutateAsync();
        selection.clear();
        setPage(0);
      } else {
        await purge.mutateAsync(purgeTarget.docs.map((d) => d.id));
        afterRemoving(purgeTarget.docs.length);
      }
    } catch { /* toast */ }
    setPurgeTarget(null);
  };

  const preview = (doc) =>
    trashService.preview(doc.id).catch((err) => toast.error(errorMessage(err)));

  return (
    <>
      <Toolbar
        left={
          selectedDocs.length > 0 ? (
            <>
              <ToolButton icon={<X className="size-5" />} label="Clear selection" onClick={selection.clear} />
              <span className="whitespace-nowrap text-sm font-medium">{selectedDocs.length} selected</span>
              <div className="h-6 w-px shrink-0 bg-zinc-300 dark:bg-zinc-700" aria-hidden="true" />
              <ToolButton icon={<RotateCcw className="size-5" />} label="Restore selected" disabled={busy}
                onClick={() => doRestore(selectedDocs)} />
              <ToolButton icon={<Trash2 className="size-5" />} label="Delete selected forever" disabled={busy}
                onClick={() => setPurgeTarget({ kind: "docs", docs: selectedDocs })} />
            </>
          ) : (
            <label className="relative w-72 max-w-full">
              <span className="sr-only">Search the Trash</span>
              <Search className="pointer-events-none absolute left-3 top-1/2 size-4 -translate-y-1/2 text-zinc-500" />
              <input
                value={q}
                onChange={(e) => onSearch(e.target.value)}
                placeholder="Search by file name or owner"
                className="h-9 w-full rounded-full border border-zinc-200 bg-white pl-9 pr-8 text-sm outline-none focus-visible:border-ring focus-visible:ring-3 focus-visible:ring-ring/50 dark:border-zinc-700 dark:bg-zinc-900"
              />
              {q && (
                <button type="button" aria-label="Clear search" onClick={() => onSearch("")}
                  className="absolute right-2 top-1/2 -translate-y-1/2 rounded-full p-1 text-zinc-500 hover:bg-zinc-200 dark:hover:bg-zinc-800">
                  <X className="size-3.5" />
                </button>
              )}
            </label>
          )
        }
        right={
          <>
            <ActionButton icon={Trash2} label="Empty Trash" variant="danger"
              disabled={busy || total === 0 || !!search}
              title={search ? "Clear the search to empty the whole Trash" : "Empty Trash"}
              className="disabled:cursor-default disabled:opacity-40"
              onClick={() => setPurgeTarget({ kind: "all" })} />
            {total > 0 && (
              <span className="hidden px-2 text-xs text-zinc-500 sm:inline">{start} - {end} of {total}</span>
            )}
            <ToolButton icon={<BsChevronLeft />} label="Newer" onClick={() => goTo(page - 1)}
              disabled={page === 0 || isPlaceholderData} />
            <ToolButton icon={<BsChevronRight />} label="Older" onClick={() => goTo(page + 1)}
              disabled={end >= total || isPlaceholderData} />
          </>
        }
      />

      <div className="mt-6 space-y-4">
        <div className="flex items-start gap-3 rounded-xl border border-blue-200 bg-blue-50 px-4 py-3 text-sm text-blue-900 dark:border-blue-500/30 dark:bg-blue-500/10 dark:text-blue-200">
          <Info className="mt-0.5 size-4 shrink-0" />
          <p>
            Removed files stay here for {TRASH_RETENTION_DAYS} days, then they&apos;re deleted for good.
            Restore a file to put it back where it was.
          </p>
        </div>

        <TrashTable
          docs={docs}
          isPending={isPending}
          isError={isError}
          searching={!!search}
          selection={selection}
          dimmed={isPlaceholderData}
          busy={busy}
          onPreview={preview}
          onRestore={(doc) => doRestore([doc])}
          onPurge={(doc) => setPurgeTarget({ kind: "docs", docs: [doc] })}
        />
      </div>

      <PurgeDialog
        target={purgeTarget}
        total={total}
        pending={purge.isPending || empty.isPending}
        onConfirm={confirmPurge}
        onCancel={() => setPurgeTarget(null)}
      />
    </>
  );
}

export default Trash;

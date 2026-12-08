import { useState } from "react";
import { Eye, FileText, RotateCcw, Trash2 } from "lucide-react";
import SelectAllCheckbox from "@/components/ui/SelectAllCheckBox";
import { TableSkeleton } from "@/components/skeleton/shared/TableSkeleton";
import { formatEnum } from "@/lib/format";
import { timeAgo } from "@/utils/timeAgo";

const th = "px-4 py-3 text-left text-xs font-semibold uppercase tracking-wide text-zinc-500 dark:text-zinc-400";
const iconBtn =
  "inline-flex size-8 cursor-pointer items-center justify-center rounded-md text-zinc-500 transition hover:bg-zinc-100 hover:text-zinc-900 disabled:cursor-default disabled:opacity-40 dark:hover:bg-zinc-800 dark:hover:text-zinc-100";

const DAY = 24 * 60 * 60 * 1000;

function formatSize(bytes) {
  if (bytes == null) return null;
  if (bytes < 1024) return `${bytes} B`;
  if (bytes < 1024 * 1024) return `${Math.round(bytes / 1024)} KB`;
  return `${(bytes / (1024 * 1024)).toFixed(1)} MB`;
}

const fullDate = (iso) =>
  new Date(iso).toLocaleString("en-US", { dateStyle: "medium", timeStyle: "short" });

function DeletesIn({ purgeAt, now }) {
  const days = Math.max(0, Math.ceil((new Date(purgeAt).getTime() - now) / DAY));
  const soon = days <= 3;
  return (
    <span
      title={`Deleted for good on ${fullDate(purgeAt)}`}
      className={`inline-flex rounded-full px-2 py-0.5 text-xs font-medium ${
        soon
          ? "bg-red-50 text-red-700 dark:bg-red-500/10 dark:text-red-300"
          : "bg-zinc-100 text-zinc-600 dark:bg-zinc-800 dark:text-zinc-300"
      }`}
    >
      {days === 0 ? "Today" : `${days} ${days === 1 ? "day" : "days"}`}
    </span>
  );
}

function TrashRow({ doc, now, checked, onToggle, onPreview, onRestore, onPurge, busy }) {
  const meta = [formatEnum(doc.type), formatSize(doc.sizeBytes)].filter(Boolean).join(" · ");
  return (
    <tr className={`transition-colors ${checked ? "bg-blue-50/60 dark:bg-blue-500/5" : "hover:bg-zinc-50 dark:hover:bg-zinc-800/40"}`}>
      <td className="w-10 py-3 pl-4">
        <input
          type="checkbox"
          checked={checked}
          onChange={() => onToggle(doc.id)}
          aria-label={`Select ${doc.fileName}`}
          className="size-4 cursor-pointer accent-blue-600 dark:accent-zinc-400"
        />
      </td>
      <td className="max-w-0 px-4 py-3">
        <div className="flex items-center gap-3">
          <span className="flex size-9 shrink-0 items-center justify-center rounded-lg bg-red-50 text-red-600 dark:bg-red-500/10 dark:text-red-300">
            <FileText className="size-4" />
          </span>
          <div className="min-w-0">
            <p className="truncate font-medium text-zinc-900 dark:text-zinc-100" title={doc.fileName}>{doc.fileName}</p>
            {meta && <p className="text-xs text-muted-foreground">{meta}</p>}
          </div>
        </div>
      </td>
      <td className="px-4 py-3 text-zinc-700 dark:text-zinc-300">{doc.ownerName ?? "—"}</td>
      <td className="whitespace-nowrap px-4 py-3">
        <p className="text-zinc-700 dark:text-zinc-300" title={fullDate(doc.deletedAt)}>{timeAgo(doc.deletedAt)}</p>
        {doc.deletedBy && <p className="text-xs text-muted-foreground">by @{doc.deletedBy}</p>}
      </td>
      <td className="px-4 py-3"><DeletesIn purgeAt={doc.purgeAt} now={now} /></td>
      <td className="whitespace-nowrap px-4 py-3 text-right">
        <button type="button" className={iconBtn} title="Open" aria-label={`Open ${doc.fileName}`} onClick={() => onPreview(doc)}>
          <Eye className="size-4" />
        </button>
        <button type="button" className={iconBtn} title="Restore" aria-label={`Restore ${doc.fileName}`} disabled={busy} onClick={() => onRestore(doc)}>
          <RotateCcw className="size-4" />
        </button>
        <button
          type="button"
          className={`${iconBtn} hover:text-red-600 dark:hover:text-red-400`}
          title="Delete forever"
          aria-label={`Delete ${doc.fileName} forever`}
          disabled={busy}
          onClick={() => onPurge(doc)}
        >
          <Trash2 className="size-4" />
        </button>
      </td>
    </tr>
  );
}

function TrashTable({ docs, isPending, isError, searching, selection, dimmed, busy, onPreview, onRestore, onPurge }) {
  // read the clock once per mount; "days left" doesn't need to tick while the page is open
  const [now] = useState(() => Date.now());

  if (isPending) {
    return (
      <TableSkeleton
        label="Loading the Trash…"
        headers={["", "File", "Owner", "Removed", "Deletes in", { label: "", className: "text-right" }]}
        lastAlignRight
      />
    );
  }
  if (isError) {
    return <p className="py-10 text-center text-sm text-red-500">Couldn&apos;t load the Trash.</p>;
  }
  if (docs.length === 0) {
    return (
      <div className="flex flex-col items-center justify-center rounded-xl border border-dashed border-zinc-300 bg-white px-6 py-16 text-center dark:border-zinc-700 dark:bg-zinc-900">
        <div className="mb-4 flex size-12 items-center justify-center rounded-full bg-zinc-100 text-zinc-500 dark:bg-zinc-800 dark:text-zinc-400">
          <Trash2 className="size-5" />
        </div>
        <p className="font-medium text-zinc-900 dark:text-zinc-100">
          {searching ? "No files match your search" : "The Trash is empty"}
        </p>
        <p className="mt-1 max-w-sm text-sm text-muted-foreground">
          {searching
            ? "Try a different file name or owner."
            : "Files that are removed show up here, and can be restored until they're deleted for good."}
        </p>
      </div>
    );
  }

  const ids = docs.map((d) => d.id);
  const pageSelected = ids.filter((id) => selection.selected.has(id)).length;

  return (
    <div className={`overflow-x-auto rounded-xl border border-zinc-200 bg-white transition-opacity dark:border-zinc-800 dark:bg-zinc-900 ${dimmed ? "opacity-60" : ""}`}>
      <table className="w-full min-w-[760px] table-fixed text-left text-sm">
        <colgroup>
          <col className="w-10" />
          <col />
          <col className="w-44" />
          <col className="w-36" />
          <col className="w-28" />
          <col className="w-32" />
        </colgroup>
        <thead className="border-b border-zinc-200 dark:border-zinc-800">
          <tr>
            <th className="py-3 pl-4">
              <SelectAllCheckbox
                checked={pageSelected === ids.length}
                indeterminate={pageSelected > 0 && pageSelected < ids.length}
                onChange={() => (pageSelected === ids.length ? selection.clear() : selection.setAll(ids))}
              />
            </th>
            <th className={th}>File</th>
            <th className={th}>Owner</th>
            <th className={th}>Removed</th>
            <th className={th}>Deletes in</th>
            <th className={th}><span className="sr-only">Actions</span></th>
          </tr>
        </thead>
        <tbody className="divide-y divide-zinc-200 dark:divide-zinc-800">
          {docs.map((d) => (
            <TrashRow
              key={d.id}
              doc={d}
              now={now}
              checked={selection.selected.has(d.id)}
              onToggle={selection.toggle}
              onPreview={onPreview}
              onRestore={onRestore}
              onPurge={onPurge}
              busy={busy}
            />
          ))}
        </tbody>
      </table>
    </div>
  );
}

export default TrashTable;

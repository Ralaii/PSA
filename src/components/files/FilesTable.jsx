import { useState } from "react";
import { Link } from "react-router";
import { Eye, FileText, FolderOpen, Trash2 } from "lucide-react";
import { TableSkeleton } from "@/components/skeleton/shared/TableSkeleton";
import { documentTypeLabel } from "@/config/documentTypes";
import { formatDate } from "@/lib/format";

const th = "px-4 py-3 text-left text-xs font-semibold uppercase tracking-wide text-zinc-500 dark:text-zinc-400";
const iconBtn =
  "inline-flex size-8 cursor-pointer items-center justify-center rounded-md text-zinc-500 transition hover:bg-hover hover:text-zinc-900 dark:hover:bg-zinc-800 dark:hover:text-zinc-100";

const DAY = 24 * 60 * 60 * 1000;

function formatSize(bytes) {
  if (bytes == null) return null;
  if (bytes < 1024) return `${bytes} B`;
  if (bytes < 1024 * 1024) return `${Math.round(bytes / 1024)} KB`;
  return `${(bytes / (1024 * 1024)).toFixed(1)} MB`;
}

// whole days between two "YYYY-MM-DD" dates
const daysBetween = (from, to) => Math.round((Date.parse(to) - Date.parse(from)) / DAY);

function Expiry({ expiresAt, today }) {
  if (!expiresAt) return <span className="text-muted-foreground">—</span>;
  const days = daysBetween(today, expiresAt);
  if (days < 0) {
    return (
      <span className="inline-flex rounded-full bg-red-50 px-2 py-0.5 text-xs font-medium text-red-700 dark:bg-red-500/10 dark:text-red-300"
        title={`Expired ${formatDate(expiresAt)}`}>
        Expired
      </span>
    );
  }
  if (days <= 30) {
    return (
      <span className="inline-flex rounded-full bg-amber-50 px-2 py-0.5 text-xs font-medium text-amber-800 dark:bg-amber-500/10 dark:text-amber-300"
        title={`Expires ${formatDate(expiresAt)}`}>
        {days === 0 ? "Expires today" : `In ${days} ${days === 1 ? "day" : "days"}`}
      </span>
    );
  }
  return <span className="text-zinc-700 dark:text-zinc-300">{formatDate(expiresAt)}</span>;
}

/**
 * `byContractEnd` (Files › Contracts): the date column is "Ends", the date that decides the file's
 * status: its contract's end (with extensions), or the "Expires on" typed at upload.
 */
function FilesTable({ files, isPending, isError, filtered, dimmed, onOpen, onTrash, onUpload, byContractEnd = false }) {
  const dateLabel = byContractEnd ? "Ends" : "Expires";
  // the date doesn't need to change while the page is open
  const [today] = useState(() => new Date().toLocaleDateString("en-CA")); // YYYY-MM-DD, local day

  if (isPending) {
    return (
      <TableSkeleton
        label="Loading files…"
        headers={[
          { label: "File", cell: "file" },
          { label: "Owner", cell: "two", width: "w-52" },
          { label: "Uploaded", width: "w-32" },
          { label: dateLabel, cell: byContractEnd ? "two" : "text", width: "w-32" },
          { label: "", cell: "icons", align: "right", width: "w-24" },
        ]}
        tableClassName="w-full min-w-[720px] table-fixed text-left text-sm"
      />
    );
  }
  if (isError) {
    return <p className="py-10 text-center text-sm text-red-500">Couldn&apos;t load the files.</p>;
  }
  if (files.length === 0) {
    return (
      <div className="flex flex-col items-center justify-center rounded-xl border border-dashed border-zinc-300 bg-white px-6 py-16 text-center dark:border-zinc-700 dark:bg-zinc-900">
        <div className="mb-4 flex size-12 items-center justify-center rounded-full bg-zinc-100 text-zinc-500 dark:bg-zinc-800 dark:text-zinc-400">
          <FolderOpen className="size-5" />
        </div>
        <p className="font-medium text-zinc-900 dark:text-zinc-100">
          {filtered ? "No files match these filters" : "No files yet"}
        </p>
        <p className="mt-1 max-w-sm text-sm text-muted-foreground">
          {filtered
            ? "Try a different search or clear the filters."
            : "Upload contracts, IDs and certificates to an employee's record, or wait for applicants to upload theirs."}
        </p>
        {!filtered && (
          <button type="button" onClick={onUpload}
            className="mt-4 cursor-pointer rounded-md bg-blue-600 px-3 py-2 text-xs font-semibold text-white hover:bg-blue-700">
            Upload a file
          </button>
        )}
      </div>
    );
  }

  return (
    <div className={`overflow-x-auto rounded-xl border border-zinc-200 bg-white transition-opacity dark:border-zinc-800 dark:bg-zinc-900 ${dimmed ? "opacity-60" : ""}`}>
      <table className="w-full min-w-[720px] table-fixed text-left text-sm">
        <colgroup>
          <col />
          <col className="w-52" />
          <col className="w-32" />
          <col className="w-32" />
          <col className="w-24" />
        </colgroup>
        <thead className="border-b border-zinc-200 dark:border-zinc-800">
          <tr>
            <th className={th}>File</th>
            <th className={th}>Owner</th>
            <th className={th}>Uploaded</th>
            <th className={th}>{dateLabel}</th>
            <th className={th}><span className="sr-only">Actions</span></th>
          </tr>
        </thead>
        <tbody className="divide-y divide-zinc-200 dark:divide-zinc-800">
          {files.map((f) => {
            const meta = [documentTypeLabel(f.type), formatSize(f.sizeBytes)].filter(Boolean).join(" · ");
            return (
              <tr key={f.id} className="hover:bg-hover dark:hover:bg-zinc-800/40">
                <td className="max-w-0 px-4 py-3">
                  <button type="button" onClick={() => onOpen(f)} className="flex w-full cursor-pointer items-center gap-3 text-left">
                    <span className="flex size-9 shrink-0 items-center justify-center rounded-lg bg-blue-50 text-blue-600 dark:bg-blue-500/10 dark:text-blue-300">
                      <FileText className="size-4" />
                    </span>
                    <span className="min-w-0">
                      <span className="block truncate font-medium text-zinc-900 hover:underline dark:text-zinc-100" title={f.fileName}>
                        {f.fileName}
                      </span>
                      <span className="block text-xs text-muted-foreground">{meta}</span>
                    </span>
                  </button>
                </td>
                <td className="max-w-0 px-4 py-3">
                  {f.employeeId ? (
                    <Link to={`/employee/${f.employeeId}`} className="group block min-w-0">
                      <span className="block truncate text-zinc-800 group-hover:underline dark:text-zinc-200">{f.ownerName ?? "—"}</span>
                      <span className="block text-xs text-muted-foreground">{f.employeeNumber}</span>
                    </Link>
                  ) : (
                    <>
                      <span className="block truncate text-zinc-800 dark:text-zinc-200">{f.ownerName ?? "—"}</span>
                      <span className="block text-xs text-muted-foreground">Applicant</span>
                    </>
                  )}
                </td>
                <td className="whitespace-nowrap px-4 py-3 text-zinc-700 dark:text-zinc-300">{formatDate(f.uploadedAt)}</td>
                <td className="whitespace-nowrap px-4 py-3">
                  {byContractEnd ? (
                    <>
                      <Expiry expiresAt={f.endsOn} today={today} />
                      {f.endsFrom && (
                        <span className="block text-xs text-muted-foreground">
                          {f.endsFrom === "CONTRACT" ? "Contract end" : "File expiry"}
                        </span>
                      )}
                    </>
                  ) : (
                    <Expiry expiresAt={f.expiresAt} today={today} />
                  )}
                </td>
                <td className="whitespace-nowrap px-4 py-3 text-right">
                  <button type="button" className={iconBtn} title="Open" aria-label={`Open ${f.fileName}`} onClick={() => onOpen(f)}>
                    <Eye className="size-4" />
                  </button>
                  <button type="button" className={`${iconBtn} hover:text-red-600 dark:hover:text-red-400`} title="Move to Trash"
                    aria-label={`Move ${f.fileName} to Trash`} onClick={() => onTrash(f)}>
                    <Trash2 className="size-4" />
                  </button>
                </td>
              </tr>
            );
          })}
        </tbody>
      </table>
    </div>
  );
}

export default FilesTable;

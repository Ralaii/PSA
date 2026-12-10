import { ClipboardList, SearchX, Trash2 } from "lucide-react";
import CoeRequestTableSkeleton from "@/components/coe/CoeRequestTableSkeleton";
import EmptyState from "@/components/ui/EmptyState";
import CoeRequestTable from "@/components/coe/CoeRequestTable";

const chip =
  "cursor-pointer whitespace-nowrap rounded-full border px-3 py-1 text-xs font-medium transition-colors";
const idle =
  "border-zinc-200 bg-white text-zinc-600 hover:border-zinc-300 hover:text-zinc-900 dark:border-zinc-800 dark:bg-zinc-900 dark:text-zinc-400 dark:hover:text-zinc-100";
const active =
  "border-psa-navy bg-psa-navy text-white dark:border-zinc-100 dark:bg-zinc-100 dark:text-zinc-900";
const VIEWS = [
  { value: false, label: "Logged" },
  { value: true, label: "Deleted" },
];

/** Logged entries, or the deleted ones (which can be restored). */
export function CoeLogViewFilter({ deleted, onChange }) {
  return (
    <div role="group" aria-label="Show logged or deleted entries" className="flex flex-wrap items-center gap-2">
      {VIEWS.map((v) => (
        <button
          key={String(v.value)}
          type="button"
          aria-pressed={deleted === v.value}
          onClick={() => onChange(v.value)}
          className={`${chip} ${deleted === v.value ? active : idle}`}
        >
          {v.label}
        </button>
      ))}
      {deleted && (
        <span className="text-xs text-zinc-500 dark:text-zinc-400">
          Deleted entries keep their COE file. Restore one to put it back in the log.
        </span>
      )}
    </div>
  );
}

/**
 * Employee page › COE Request Log: every COE someone asked for (walk-in or email), across all
 * employees, newest first. Requests are logged from the COE tab; previews aren't logged.
 */
function CoeRequestLogTab({ rows, isPending, isError, dimmed, query, deleted = false }) {
  if (isPending) {
    return (
      <div className="rounded-xl border border-zinc-200 bg-white dark:border-zinc-800 dark:bg-zinc-900">
        <CoeRequestTableSkeleton showEmployee />
      </div>
    );
  }
  if (isError) {
    return (
      <p className="py-10 text-center text-sm text-red-500">
        Failed to load the COE request log. Check your connection and try again.
      </p>
    );
  }
  if (rows.length === 0) {
    if (deleted && !query) {
      return <EmptyState bordered icon={Trash2} title="No deleted entries" body="Entries you delete from the log show up here." />;
    }
    return query ? (
      <EmptyState bordered icon={SearchX} title="No matching requests" body={`Nothing matches “${query}”.`} />
    ) : (
      <EmptyState bordered icon={ClipboardList} title="No COE requests logged yet"
        body="When someone asks for a COE, generate it in the COE tab and click Log request." />
    );
  }

  return (
    <div className="rounded-xl border border-zinc-200 bg-white dark:border-zinc-800 dark:bg-zinc-900">
      <CoeRequestTable rows={rows} showEmployee dimmed={dimmed} deleted={deleted} />
    </div>
  );
}

export default CoeRequestLogTab;

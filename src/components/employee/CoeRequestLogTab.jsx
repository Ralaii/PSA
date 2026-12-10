import { ClipboardList, SearchX } from "lucide-react";
import { TableSkeleton } from "@/components/skeleton/shared/TableSkeleton";
import EmptyState from "@/components/ui/EmptyState";
import CoeRequestTable from "@/components/coe/CoeRequestTable";

const HEADERS = ["Date received", "Employee", "Channel", "Purpose", "Reference no.", "COE no.", "Logged by"];

/**
 * Employee page › COE Request Log: every COE someone asked for (walk-in or email), across all
 * employees, newest first. Requests are logged from the COE tab; previews aren't logged.
 */
function CoeRequestLogTab({ rows, isPending, isError, dimmed, query }) {
  if (isPending) return <TableSkeleton label="Loading COE requests…" headers={HEADERS} />;
  if (isError) {
    return (
      <p className="py-10 text-center text-sm text-red-500">
        Failed to load the COE request log. Check your connection and try again.
      </p>
    );
  }
  if (rows.length === 0) {
    return query ? (
      <EmptyState bordered icon={SearchX} title="No matching requests" body={`Nothing matches “${query}”.`} />
    ) : (
      <EmptyState bordered icon={ClipboardList} title="No COE requests logged yet"
        body="When someone asks for a COE, generate it in the COE tab and click Log request." />
    );
  }

  return (
    <div className="rounded-xl border border-zinc-200 bg-white dark:border-zinc-800 dark:bg-zinc-900">
      <CoeRequestTable rows={rows} showEmployee dimmed={dimmed} />
    </div>
  );
}

export default CoeRequestLogTab;

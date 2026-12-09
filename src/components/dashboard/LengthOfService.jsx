import DashboardTable from "./DashboardTable";
import { formatServiceLength } from "@/utils/employee";
import ReviewFlagBadge from "@/components/employeeDetail/ReviewFlagBadge";

// Recorded service: the days of every contract and extension, most first.
function LengthOfService({ rows = [], isPending, isError }) {

  return (
    <DashboardTable
      title="Length of service"
      headers={["Employee", "Length"]}
      isPending={isPending}
      isError={isError}
      emptyText="No current personnel yet."
      rows={rows.map((r) => ({
        key: r.id,
        to: `/employee/${r.id}`,
        cells: [
          `${r.firstName} ${r.lastName}`,
          <span key="len" className="flex flex-wrap items-center gap-2">
            {formatServiceLength(r.serviceLength, { short: true }) ?? "No contracts yet"}
            <ReviewFlagBadge serviceLength={r.serviceLength} />
          </span>,
        ],
      }))}
    />
  );
}

export default LengthOfService;

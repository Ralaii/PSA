import DashboardTable from "./DashboardTable";
import { formatTenure, monthsBetween, parseDay } from "./dates";

function LengthOfService({ rows = [], asOf, isPending, isError }) {
  const today = parseDay(asOf) ?? new Date();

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
        cells: [`${r.firstName} ${r.lastName}`, formatTenure(monthsBetween(parseDay(r.hireDate), today))],
      }))}
    />
  );
}

export default LengthOfService;

import DashboardTable from "./DashboardTable";
import { daysUntil, formatShortDate, parseDay } from "./dates";

function ContractsEnding({ data, asOf, isPending, isError }) {
  const today = parseDay(asOf) ?? new Date();
  const items = data?.items ?? [];
  const windowDays = data?.windowDays ?? 90;
  const total = data?.total ?? 0;

  return (
    <DashboardTable
      title="Contracts ending soon"
      headers={["Employee", "Ends"]}
      isPending={isPending}
      isError={isError}
      emptyText={`No contracts end in the next ${windowDays} days.`}
      footer={total > items.length ? `Showing ${items.length} of ${total}` : null}
      rows={items.map((r) => {
        const end = parseDay(r.endDate);
        const ended = daysUntil(end, today) < 0;
        return {
          key: r.id,
          to: `/employee/${r.id}`,
          cells: [
            `${r.firstName} ${r.lastName}`,
            <span key="end" className={ended ? "text-red-600 dark:text-red-400" : undefined}>
              {formatShortDate(end)}
              {ended && " (ended)"}
            </span>,
          ],
        };
      })}
    />
  );
}

export default ContractsEnding;

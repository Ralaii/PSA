import { Hourglass, SearchX } from "lucide-react";
import CellLink from "../ui/CellLink";
import { TableSkeleton } from "@/components/skeleton/shared/TableSkeleton";
import EmptyState from "@/components/ui/EmptyState";
import ReviewFlagBadge from "@/components/employeeDetail/ReviewFlagBadge";
import { formatServiceLength } from "@/utils/employee";
import { formatDate } from "@/lib/format";

const th =
  "whitespace-nowrap px-4 py-3 text-left text-xs font-semibold uppercase tracking-wide text-zinc-500 dark:text-zinc-400";
const cell = "text-sm text-zinc-600 dark:text-zinc-300";

const HEADERS = [
  "#",
  "Employee No.",
  "Name",
  "Position",
  "Hired",
  "Length of service",
  { label: "Days", className: "text-right" },
];
// the loading placeholder, cell by cell like the rows below
const SKELETON = [
  { label: "#", cell: "num" },
  { label: "Employee No.", cell: "mono" },
  "Name",
  "Position",
  "Hired",
  "Length of service",
  { label: "Days", className: "text-right", cell: "num", align: "right" },
];

/**
 * Current personnel ranked by recorded service: every contract and extension, gaps excluded.
 * Service in other agencies isn't counted. The 5-year badge is a review aid, not an eligibility decision.
 */
function LengthOfServiceTable({ items, startRank = 1, isPending, isError, dimmed, query, reviewOnly, detailEmployee }) {
  if (isPending) {
    return <TableSkeleton label="Loading length of service…" headers={SKELETON} thClassName={th} />;
  }
  if (isError) {
    return (
      <p className="py-10 text-center text-sm text-red-500">
        Failed to load length of service. Check your connection and try again.
      </p>
    );
  }
  if (items.length === 0) {
    return query ? (
      <EmptyState bordered icon={SearchX} title="No matching employees"
        body={`Nothing matches “${query}”${reviewOnly ? " among those due for review" : ""}.`} />
    ) : (
      <EmptyState bordered icon={Hourglass}
        title={reviewOnly ? "No one is due for review" : "No current personnel yet"}
        body={reviewOnly
          ? "Employees show up here once their recorded service reaches 1,800 days (5 years)."
          : "Employees show up here once they're added with a contract."} />
    );
  }

  return (
    <div className={`overflow-x-auto rounded-xl border border-zinc-200 bg-white transition-opacity dark:border-zinc-800 dark:bg-zinc-900 ${dimmed ? "opacity-60" : ""}`}>
      <table className="w-full min-w-160 text-left text-sm">
        <thead className="border-b border-zinc-200 dark:border-zinc-800">
          <tr>
            {HEADERS.map((h) => {
              const label = typeof h === "string" ? h : h.label;
              return <th key={label} className={`${th} ${h.className ?? ""}`}>{label}</th>;
            })}
          </tr>
        </thead>
        <tbody className="divide-y divide-zinc-200 dark:divide-zinc-800">
          {items.map((r, i) => {
            const to = detailEmployee(r);
            return (
              <tr key={r.id} className="transition-colors hover:bg-hover dark:hover:bg-zinc-800/50">
                <td className="p-0">
                  <CellLink to={to} className={`${cell} tabular-nums text-zinc-400`}>{startRank + i}</CellLink>
                </td>
                <td className="whitespace-nowrap p-0">
                  <CellLink to={to} className={`${cell} font-mono text-xs`}>{r.employeeNumber}</CellLink>
                </td>
                <td className="p-0">
                  <CellLink to={to} focusable className="text-sm font-medium text-zinc-900 dark:text-zinc-100">
                    {`${r.firstName} ${r.lastName}`}
                  </CellLink>
                </td>
                <td className="whitespace-nowrap p-0">
                  <CellLink to={to} className={cell}>{r.position || "—"}</CellLink>
                </td>
                <td className="whitespace-nowrap p-0">
                  <CellLink to={to} className={cell}>{formatDate(r.hireDate) ?? "—"}</CellLink>
                </td>
                <td className="p-0">
                  <CellLink to={to} className={`${cell} flex flex-wrap items-center gap-2`}>
                    {formatServiceLength(r.serviceLength) ?? "No contracts yet"}
                    <ReviewFlagBadge serviceLength={r.serviceLength} />
                  </CellLink>
                </td>
                <td className="whitespace-nowrap p-0 text-right">
                  <CellLink to={to} className={`${cell} justify-end tabular-nums`}>
                    {(r.serviceLength?.days ?? 0).toLocaleString()}
                  </CellLink>
                </td>
              </tr>
            );
          })}
        </tbody>
      </table>
    </div>
  );
}

export default LengthOfServiceTable;

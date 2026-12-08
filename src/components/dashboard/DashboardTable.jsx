import { useNavigate } from "react-router";
import SectionCard from "@/components/ui/SectionCard";
import { SkeletonTableRows } from "@/components/skeleton/shared/TableSkeleton";

const th = "px-5 py-2.5 text-left text-xs font-medium text-zinc-500 dark:text-zinc-400";

// A titled two-column table. rows: [{ key, to, cells: [left, right] }]
function DashboardTable({ title, headers, rows = [], isPending, isError, emptyText, footer }) {
  const navigate = useNavigate();

  return (
    <SectionCard title={title}>
      <table className="w-full text-left text-sm">
        <thead className="border-b border-zinc-200 dark:border-zinc-800">
          <tr>
            {headers.map((h) => (
              <th key={h} className={th}>{h}</th>
            ))}
          </tr>
        </thead>
        <tbody className="divide-y divide-zinc-100 dark:divide-zinc-800">
          {isPending ? (
            <SkeletonTableRows columns={headers.length} rows={5} cellClassName="px-5 py-3" />
          ) : isError ? (
            <tr><td colSpan={headers.length} className="px-5 py-8 text-center text-sm text-red-500">Couldn't load this list.</td></tr>
          ) : rows.length === 0 ? (
            <tr><td colSpan={headers.length} className="px-5 py-8 text-center text-sm text-zinc-500">{emptyText}</td></tr>
          ) : (
            rows.map((r) => (
              <tr
                key={r.key}
                onClick={() => navigate(r.to)}
                className="cursor-pointer hover:bg-zinc-50 dark:hover:bg-zinc-800/50"
              >
                {r.cells.map((c, i) => (
                  <td key={i} className="px-5 py-3 text-zinc-800 dark:text-zinc-200">{c}</td>
                ))}
              </tr>
            ))
          )}
        </tbody>
      </table>
      {footer && !isPending && (
        <p className="border-t border-zinc-200 px-5 py-2.5 text-xs text-zinc-500 dark:border-zinc-800 dark:text-zinc-400">{footer}</p>
      )}
    </SectionCard>
  );
}

export default DashboardTable;

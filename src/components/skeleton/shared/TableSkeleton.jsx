// Table placeholders: rows for an existing <tbody>, or a whole table.
import { Skeleton } from "@/components/ui/skeleton";
import { cn } from "@/lib/utils";
import { Busy } from "./Busy";
import { widthAt } from "./widths";

/**
 * Rows for an existing <tbody>.
 * columns: number of cells; cellClassName: padding to match the real cells.
 */
export function SkeletonTableRows({ columns, rows = 6, cellClassName = "px-4 py-3.5", lastAlignRight = false }) {
  return Array.from({ length: rows }, (_, r) => (
    <tr key={r} aria-hidden="true">
      {Array.from({ length: columns }, (_, c) => {
        const last = c === columns - 1;
        return (
          <td key={c} className={cellClassName}>
            <Skeleton
              className={cn(
                "h-4",
                last && lastAlignRight ? "ml-auto w-16" : c === 0 ? "w-20" : widthAt(r + c)
              )}
            />
          </td>
        );
      })}
    </tr>
  ));
}

/**
 * A whole table card with the real column headers.
 * headers: [label] or [{ label, className }]
 */
export function TableSkeleton({
  label = "Loading…",
  headers,
  rows = 8,
  className = "overflow-x-auto rounded-xl border border-zinc-200 bg-white dark:border-zinc-800 dark:bg-zinc-900",
  theadClassName = "border-b border-zinc-200 dark:border-zinc-800",
  thClassName = "px-4 py-3 text-left text-xs font-semibold uppercase tracking-wide text-zinc-500 dark:text-zinc-400",
  lastAlignRight = false,
}) {
  const cols = headers.map((h) => (typeof h === "string" ? { label: h } : h));
  return (
    <Busy label={label} className={className}>
      <table className="w-full min-w-[640px] text-left text-sm">
        <thead className={theadClassName}>
          <tr>
            {cols.map((h) => (
              <th key={h.label} className={cn(thClassName, h.className)}>{h.label}</th>
            ))}
          </tr>
        </thead>
        <tbody className="divide-y divide-zinc-200 dark:divide-zinc-800">
          <SkeletonTableRows columns={cols.length} rows={rows} lastAlignRight={lastAlignRight} />
        </tbody>
      </table>
    </Busy>
  );
}

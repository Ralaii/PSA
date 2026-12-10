// Table placeholders: rows for an existing <tbody>, or a whole table.
import { Skeleton } from "@/components/ui/skeleton";
import { cn } from "@/lib/utils";
import { Busy } from "./Busy";
import { widthAt } from "./widths";

/*
 * Each column can say what its real cells look like, so the placeholder has the same row height
 * and shapes as the loaded table and nothing jumps when the data arrives:
 *   "text"   one line of text-sm (default)        "mono"   a short code, e.g. an employee no.
 *   "num"    a short number                       "two"    a line plus a smaller line under it
 *   "avatar" initials circle + two lines          "file"   file icon tile + two lines
 *   "badge"  a status pill                        "button" a small outlined button
 *   "icons"  `icons` icon buttons (default 2)     "check"  a checkbox
 */

const line = (width, right, height = "h-4") => (
  <div className={cn("flex h-5 items-center", right && "justify-end")}>
    <Skeleton className={cn(height, width)} />
  </div>
);

const twoLines = (width, right) => (
  <div className="min-w-0 flex-1">
    {line(width, right)}
    <div className={cn("flex h-4 items-center", right && "justify-end")}>
      <Skeleton className="h-3 w-1/3" />
    </div>
  </div>
);

function SkeletonCell({ cell = "text", icons = 2, right, r, c }) {
  const width = widthAt(r + c);
  switch (cell) {
    case "mono":
      return line("w-20", right, "h-3.5");
    case "num":
      return line("w-8", right);
    case "two":
      return twoLines(width, right);
    case "avatar":
      return (
        <div className="flex items-center gap-3">
          <Skeleton className="size-8 shrink-0 rounded-full" />
          {twoLines(width)}
        </div>
      );
    case "file":
      return (
        <div className="flex items-center gap-3">
          <Skeleton className="size-9 shrink-0 rounded-lg" />
          {twoLines(width)}
        </div>
      );
    case "badge":
      return line("w-16 rounded-full", right, "h-5");
    case "button":
      return <Skeleton className={cn("h-7 w-28 rounded-lg", right && "ml-auto")} />;
    case "icons":
      return (
        <div className={cn("flex gap-1", right && "justify-end")}>
          {Array.from({ length: icons }, (_, i) => <Skeleton key={i} className="size-7 rounded-md" />)}
        </div>
      );
    case "check":
      return <Skeleton className={cn("size-4 rounded", right && "ml-auto")} />;
    default:
      return line(c === 0 ? "w-20" : width, right);
  }
}

const toColumn = (h) => (typeof h === "string" ? { label: h } : h);

/**
 * Rows for an existing <tbody>.
 * columns: a number of plain text cells, or column specs ({ cell, icons, align, pad }) as described above.
 * cellClassName: padding to match the real cells (a column's `pad` overrides it).
 */
export function SkeletonTableRows({ columns, rows = 6, cellClassName = "px-4 py-3", lastAlignRight = false }) {
  const specs = typeof columns === "number" ? Array.from({ length: columns }, () => ({})) : columns.map(toColumn);
  return Array.from({ length: rows }, (_, r) => (
    <tr key={r} aria-hidden="true">
      {specs.map((s, c) => {
        const right = s.align === "right" || (lastAlignRight && c === specs.length - 1);
        return (
          <td key={c} className={cn(s.pad ?? cellClassName, "align-middle")}>
            <SkeletonCell cell={s.cell} icons={s.icons} right={right} r={r} c={c} />
          </td>
        );
      })}
    </tr>
  ));
}

/**
 * A whole table card with the real column headers.
 * headers: [label] or [{ label, className, cell, icons, align, pad, width }]
 *   `width` (a Tailwind width class) builds a <colgroup>, for tables using table-fixed.
 * tableClassName: the real table's classes (min width, table-fixed).
 */
export function TableSkeleton({
  label = "Loading…",
  headers,
  rows = 8,
  className = "overflow-x-auto rounded-xl border border-zinc-200 bg-white dark:border-zinc-800 dark:bg-zinc-900",
  tableClassName = "w-full min-w-[640px] text-left text-sm",
  theadClassName = "border-b border-zinc-200 dark:border-zinc-800",
  thClassName = "px-4 py-3 text-left text-xs font-semibold uppercase tracking-wide text-zinc-500 dark:text-zinc-400",
  cellClassName,
  lastAlignRight = false,
}) {
  const cols = headers.map(toColumn);
  const fixedWidths = cols.some((h) => h.width);
  return (
    <Busy label={label} className={className}>
      <table className={tableClassName}>
        {fixedWidths && (
          <colgroup>
            {cols.map((h, i) => <col key={i} className={h.width} />)}
          </colgroup>
        )}
        <thead className={theadClassName}>
          <tr>
            {cols.map((h, i) => (
              <th key={i} className={cn(thClassName, h.className)}>
                {h.label}
                {!h.label && (h.cell === "icons" || h.cell === "button") && <span className="sr-only">Actions</span>}
              </th>
            ))}
          </tr>
        </thead>
        <tbody className="divide-y divide-zinc-200 dark:divide-zinc-800">
          <SkeletonTableRows columns={cols} rows={rows} cellClassName={cellClassName} lastAlignRight={lastAlignRight} />
        </tbody>
      </table>
    </Busy>
  );
}

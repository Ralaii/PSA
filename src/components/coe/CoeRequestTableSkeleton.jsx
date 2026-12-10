import { TableSkeleton } from "@/components/skeleton/shared/TableSkeleton";

/**
 * Loading placeholder shaped like CoeRequestTable: same columns, header and cell padding.
 * Place it where the table goes (inside the card or panel that wraps the table).
 */
function CoeRequestTableSkeleton({ showEmployee = false, rows = 6 }) {
  return (
    <TableSkeleton
      label="Loading COE requests…"
      rows={rows}
      className="overflow-x-auto"
      tableClassName={`w-full text-sm ${showEmployee ? "min-w-[60rem]" : "min-w-[48rem]"}`}
      thClassName="px-4 py-2.5 text-left text-xs font-semibold uppercase tracking-wide text-zinc-500 dark:text-zinc-400"
      headers={[
        "Date received",
        ...(showEmployee ? [{ label: "Employee", cell: "two" }] : []),
        { label: "Channel", cell: "badge" },
        "Purpose",
        { label: "Reference no.", cell: "mono" },
        { label: "COE no.", cell: "mono" },
        "Logged by",
        { label: "", cell: "button", align: "right" },
      ]}
    />
  );
}

export default CoeRequestTableSkeleton;

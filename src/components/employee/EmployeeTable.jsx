import { Plus, SearchX, Users } from "lucide-react";
import EmployeeRow from "./EmployeeRow";
import { TableSkeleton } from "@/components/skeleton/shared/TableSkeleton";
import EmptyState, { EmptyStateButton } from "@/components/ui/EmptyState";

const th =
  "whitespace-nowrap px-4 py-3 text-left text-xs font-semibold uppercase tracking-wide text-zinc-500 dark:text-zinc-400";

const HEADERS = ["Employee No.", "Name", "Position", "Department", "Status", { label: "Actions", className: "text-right" }];

function EmployeeTable({ items, isPending, isError, dimmed, query, statusLabel, onAdd, onPreviewCoe, detailEmployee }) {
  if (isPending) {
    return <TableSkeleton label="Loading employees…" headers={HEADERS} lastAlignRight />;
  }
  if (isError) {
    return (
      <p className="py-10 text-center text-sm text-red-500">
        Failed to load employees. Check your connection and try again.
      </p>
    );
  }
  if (items.length === 0 && query) {
    const scope = statusLabel ? " among " + statusLabel.toLowerCase() + " employees" : "";
    return (
      <EmptyState
        bordered
        icon={SearchX}
        title="No matching employees"
        body={`Nothing matches “${query}”${scope}. Try a different name or employee number.`}
      />
    );
  }
  if (items.length === 0 && statusLabel) {
    return (
      <EmptyState
        bordered
        icon={Users}
        title={`No ${statusLabel.toLowerCase()} employees`}
        body="Employees will show up here when their status changes to this."
      />
    );
  }
  if (items.length === 0) {
    return (
      <EmptyState
        bordered
        icon={Users}
        title="No employees yet"
        body="Add an employee to start building your records."
        action={<EmptyStateButton icon={Plus} label="Add New Employee" onClick={onAdd} />}
      />
    );
  }

  return (
    <div
      className={`overflow-x-auto rounded-xl border border-zinc-200 bg-white transition-opacity dark:border-zinc-800 dark:bg-zinc-900 ${
        dimmed ? "opacity-60" : ""
      }`}
    >
      <table className="w-full min-w-160 text-left text-sm">
        <thead className="border-b border-zinc-200 dark:border-zinc-800">
          <tr>
            {HEADERS.map((h) => {
              const label = typeof h === "string" ? h : h.label;
              return (
                <th key={label} className={`${th} ${h.className ?? ""}`}>
                  {label}
                </th>
              );
            })}
          </tr>
        </thead>
        <tbody className="divide-y divide-zinc-200 dark:divide-zinc-800">
          {items.map((e) => (
            <EmployeeRow
              key={e.id}
              employee={e}
              onPreviewCoe={onPreviewCoe}
              detailEmployee={detailEmployee}
            />
          ))}
        </tbody>
      </table>
    </div>
  );
}

export default EmployeeTable;

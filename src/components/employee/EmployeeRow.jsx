import { FileText } from "lucide-react";
import CellLink from "../ui/CellLink";
import { getInitials } from "@/utils/format";
import Badge from "../ui/Badge";
import { getEmployeeStatus } from "@/config/employee/employeeStatus";

const cell = "text-sm text-zinc-600 dark:text-zinc-300";

function EmployeeRow({ employee: e, onPreviewCoe, detailEmployee }) {
  const to = detailEmployee(e);

  return (
    <tr className="transition-colors hover:bg-zinc-50 dark:hover:bg-zinc-800/50">
      <td className="whitespace-nowrap p-0">
        <CellLink to={to} className={`${cell} font-mono text-xs`}>
          {e.employeeNumber}
        </CellLink>
      </td>

      <td className="p-0">
        <CellLink to={to} focusable className="flex items-center gap-3 py-2.5">
          <span
            className="flex size-8 shrink-0 items-center justify-center rounded-full bg-blue-100 text-[11px] font-semibold text-blue-700 dark:bg-blue-500/15 dark:text-blue-300"
            aria-hidden="true"
          >
            {getInitials(e.name)}
          </span>
          <span className="min-w-0">
            <span className="block truncate text-sm font-medium text-zinc-900 dark:text-zinc-100">
              {e.name}
            </span>
            {e.email && (
              <span className="block truncate text-xs text-zinc-500 dark:text-zinc-400">{e.email}</span>
            )}
          </span>
        </CellLink>
      </td>

      <td className="whitespace-nowrap p-0">
        <CellLink to={to} className={cell}>{e.position || "—"}</CellLink>
      </td>

      <td className="p-0">
        <CellLink to={to} className={cell}>{e.department || "—"}</CellLink>
      </td>

      <td className="whitespace-nowrap p-0">
        <CellLink to={to}>
          {e.status ? (
            <Badge cls={getEmployeeStatus(e.status).cls}>{getEmployeeStatus(e.status).label}</Badge>
          ) : (
            <span className={cell}>—</span>
          )}
        </CellLink>
      </td>

      <td className="px-4 py-2">
        <div className="flex justify-end">
          <button
            type="button"
            onClick={() => onPreviewCoe?.(e)}
            aria-label={`Generate COE for ${e.name}`}
            className="inline-flex cursor-pointer items-center gap-1.5 whitespace-nowrap rounded-lg border border-zinc-300 px-3 py-1.5 text-xs font-medium text-zinc-700 transition hover:bg-zinc-100 dark:border-zinc-700 dark:text-zinc-200 dark:hover:bg-zinc-800"
          >
            <FileText className="size-3.5" aria-hidden="true" />
            Generate COE
          </button>
        </div>
      </td>
    </tr>
  );
}

export default EmployeeRow;

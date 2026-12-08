import { FileText } from "lucide-react";
import CellLink from "../ui/CellLink";

const cell = "text-sm text-zinc-600 dark:text-zinc-300";

function EmployeeRow({ employee: e, onPreviewCoe, detailEmployee }) {
  const to = detailEmployee(e);

  return (
    <tr className="transition-colors hover:bg-zinc-300 dark:hover:bg-zinc-800/50">
      <td className="whitespace-nowrap p-0">
        <CellLink to={to} className={`${cell} font-mono`}>
          {e.employeeNumber}
        </CellLink>
      </td>

      <td className="whitespace-nowrap p-0">
        <CellLink to={to} focusable className="text-sm font-medium text-zinc-900 dark:text-zinc-100">
          {e.name}
        </CellLink>
      </td>

      <td className="whitespace-nowrap p-0">
        <CellLink to={to} className={cell}>{e.position}</CellLink>
      </td>

      <td className="p-0">
        <CellLink to={to} className={cell}>{e.department}</CellLink>
      </td>

      <td className="px-4 py-2">
        <div className="flex justify-end">
          <button
            type="button"
            onClick={() => onPreviewCoe?.(e)}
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
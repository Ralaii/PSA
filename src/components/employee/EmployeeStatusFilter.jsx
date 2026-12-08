import { EMPLOYEE_STATUS_FILTERS } from "@/config/employee/employeeStatus";

const chip =
  "cursor-pointer whitespace-nowrap rounded-full border px-3 py-1 text-xs font-medium transition-colors";
const idle =
  "border-zinc-200 bg-white text-zinc-600 hover:border-zinc-300 hover:text-zinc-900 dark:border-zinc-800 dark:bg-zinc-900 dark:text-zinc-400 dark:hover:text-zinc-100";
const active =
  "border-zinc-900 bg-zinc-900 text-white dark:border-zinc-100 dark:bg-zinc-100 dark:text-zinc-900";

function EmployeeStatusFilter({ value, onChange }) {
  return (
    <div
      role="group"
      aria-label="Filter by employment status"
      className="flex gap-2 overflow-x-auto pb-1 [scrollbar-width:none] [&::-webkit-scrollbar]:hidden"
    >
      {EMPLOYEE_STATUS_FILTERS.map((f) => (
        <button
          key={f.value}
          type="button"
          aria-pressed={value === f.value}
          onClick={() => onChange(f.value)}
          className={`${chip} ${value === f.value ? active : idle}`}
        >
          {f.label}
        </button>
      ))}
    </div>
  );
}

export default EmployeeStatusFilter;

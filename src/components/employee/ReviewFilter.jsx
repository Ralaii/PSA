const chip =
  "cursor-pointer whitespace-nowrap rounded-full border px-3 py-1 text-xs font-medium transition-colors";
const idle =
  "border-zinc-200 bg-white text-zinc-600 hover:border-zinc-300 hover:text-zinc-900 dark:border-zinc-800 dark:bg-zinc-900 dark:text-zinc-400 dark:hover:text-zinc-100";
const active =
  "border-psa-navy bg-psa-navy text-white dark:border-zinc-100 dark:bg-zinc-100 dark:text-zinc-900";

const OPTIONS = [
  { value: false, label: "All current personnel" },
  { value: true, label: "For review · 5 yrs" },
];

/** Length of Service: everyone, or only those whose recorded service reached 1,800 days. */
function ReviewFilter({ value, onChange }) {
  return (
    <div role="group" aria-label="Filter by review flag" className="flex flex-wrap items-center gap-2">
      {OPTIONS.map((o) => (
        <button
          key={String(o.value)}
          type="button"
          aria-pressed={value === o.value}
          onClick={() => onChange(o.value)}
          className={`${chip} ${value === o.value ? active : idle}`}
        >
          {o.label}
        </button>
      ))}
      <span className="text-xs text-zinc-500 dark:text-zinc-400">
        Counts every contract and extension in this office; service in other agencies isn&apos;t included.
      </span>
    </div>
  );
}

export default ReviewFilter;

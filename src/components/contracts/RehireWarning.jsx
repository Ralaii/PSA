import { TriangleAlert } from "lucide-react";
import { period } from "./contractUtils";

/** Earlier contracts tagged Unsatisfactory, with their reasons. Warns; doesn't block. */
function RehireWarning({ flags = [], intro = "This person was tagged Unsatisfactory before." }) {
  if (flags.length === 0) return null;
  return (
    <div role="alert" className="rounded-lg border border-red-200 bg-red-50 px-4 py-3 text-sm text-red-800 dark:border-red-900 dark:bg-red-950/40 dark:text-red-200">
      <p className="flex items-center gap-2 font-medium">
        <TriangleAlert className="size-4 shrink-0" /> {intro}
      </p>
      <ul className="mt-2 space-y-1.5">
        {flags.map((f) => (
          <li key={f.contractId}>
            <span className="text-xs opacity-80">
              {f.title || f.positionName} · {period(f.startDate, f.endDate)}
            </span>
            <span className="block">{f.reason}</span>
          </li>
        ))}
      </ul>
    </div>
  );
}

export default RehireWarning;

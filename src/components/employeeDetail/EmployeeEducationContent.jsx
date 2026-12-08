import { GraduationCap } from "lucide-react";
import Panel from "../ui/Panel";
import EmptyState from "../ui/EmptyState";
import { formatEnum } from "@/lib/format";

// Most recent level first.
const LEVEL_ORDER = ["GRADUATE", "COLLEGE", "VOCATIONAL", "SECONDARY", "ELEMENTARY"];

function years(e) {
  if (!e.yearFrom && !e.yearTo) return null;
  return `${e.yearFrom ?? "?"} – ${e.yearTo ?? "Present"}`;
}

function EmployeeEducationContent({ education }) {
  const sorted = [...education].sort(
    (a, b) =>
      LEVEL_ORDER.indexOf(a.educationLevel) - LEVEL_ORDER.indexOf(b.educationLevel) ||
      (b.yearTo ?? 0) - (a.yearTo ?? 0)
  );

  return (
    <Panel title="Education" flush>
      {sorted.length === 0 ? (
        <EmptyState icon={GraduationCap} body="No education on record." />
      ) : (
        <ul className="divide-y divide-zinc-100 dark:divide-zinc-800">
          {sorted.map((e) => (
            <li key={e.id} className="flex items-start gap-3 px-5 py-4">
              <div className="flex size-9 shrink-0 items-center justify-center rounded-lg border border-zinc-200 text-zinc-500 dark:border-zinc-700 dark:text-zinc-400">
                <GraduationCap className="size-4" aria-hidden="true" />
              </div>
              <div className="min-w-0 flex-1">
                <div className="flex flex-wrap items-baseline justify-between gap-x-4">
                  <p className="text-sm font-medium text-zinc-900 dark:text-zinc-100">
                    {e.schoolName || "Unnamed school"}
                  </p>
                  {years(e) && (
                    <p className="text-xs tabular-nums text-zinc-500 dark:text-zinc-400">{years(e)}</p>
                  )}
                </div>
                <p className="text-sm text-zinc-600 dark:text-zinc-300">
                  {[formatEnum(e.educationLevel), e.course].filter(Boolean).join(" · ")}
                </p>
                {(e.highestLevel || e.honors) && (
                  <p className="mt-1 text-xs text-zinc-500 dark:text-zinc-400">
                    {[e.highestLevel && `Highest level: ${e.highestLevel}`, e.honors]
                      .filter(Boolean)
                      .join(" · ")}
                  </p>
                )}
              </div>
            </li>
          ))}
        </ul>
      )}
    </Panel>
  );
}

export default EmployeeEducationContent;

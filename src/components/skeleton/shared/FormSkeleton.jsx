// Form placeholders: label + input grids and section cards.
import { Skeleton } from "@/components/ui/skeleton";
import { cn } from "@/lib/utils";
import { Busy } from "./Busy";

/** Label + input pairs in a grid, like the edit forms. */
export function FieldsSkeleton({ fields = 6, columns = 2 }) {
  return (
    <div aria-hidden="true" className={cn("grid gap-4", columns === 2 && "md:grid-cols-2")}>
      {Array.from({ length: fields }, (_, i) => (
        <div key={i} className="space-y-2">
          <Skeleton className="h-3 w-24" />
          <Skeleton className="h-10 w-full rounded-lg" />
        </div>
      ))}
    </div>
  );
}

/** White section cards with a title, description and fields. */
export function FormSectionsSkeleton({ label = "Loading…", sections = [6, 4, 4], className }) {
  return (
    <Busy label={label} className={cn("space-y-4", className)}>
      {sections.map((fields, i) => (
        <div key={i} className="rounded-xl border border-zinc-200 bg-white p-5 dark:border-zinc-800 dark:bg-zinc-900">
          <Skeleton className="h-5 w-32" />
          <Skeleton className="mb-5 mt-2 h-3.5 w-64 max-w-full" />
          <FieldsSkeleton fields={fields} />
        </div>
      ))}
    </Busy>
  );
}

// Employee edit page.
import { Skeleton } from "@/components/ui/skeleton";
import { cn } from "@/lib/utils";
import { FormSectionsSkeleton } from "../shared/FormSkeleton";

/** Employee edit page: avatar header, tab strip and the form sections. */
export function EmployeeEditSkeleton({ label = "Loading employee…" }) {
  return (
    <div className="space-y-4 py-4">
      <div aria-hidden="true" className="flex items-center gap-4">
        <Skeleton className="size-16 shrink-0 rounded-full" />
        <div className="flex-1 space-y-2">
          <Skeleton className="h-6 w-56" />
          <Skeleton className="h-4 w-40" />
        </div>
      </div>
      <div aria-hidden="true" className="flex h-12 items-center gap-6 border-b border-zinc-200 dark:border-zinc-800">
        {["w-20", "w-24", "w-28"].map((w) => <Skeleton key={w} className={cn("h-4", w)} />)}
      </div>
      <FormSectionsSkeleton label={label} sections={[9, 4, 4]} />
    </div>
  );
}

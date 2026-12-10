// Employee edit page.
import { Skeleton } from "@/components/ui/skeleton";
import { cn } from "@/lib/utils";
import { Toolbar } from "@/components/ui/Toolbar";
import { FormSectionsSkeleton } from "../shared/FormSkeleton";

/** Employee edit page: toolbar, avatar header, tab strip and the form sections, laid out like the page. */
export function EmployeeEditSkeleton({ label = "Loading employee…" }) {
  return (
    <>
      <Toolbar
        left={
          <div aria-hidden="true" className="flex items-center gap-2">
            <Skeleton className="size-8 rounded-md" />
            <Skeleton className="h-4 w-48" />
          </div>
        }
        right={
          <div aria-hidden="true" className="flex items-center gap-2">
            <Skeleton className="h-8 w-24 rounded-md" />
            <Skeleton className="h-8 w-32 rounded-md" />
          </div>
        }
      />
      <div aria-hidden="true" className="flex items-center gap-4 py-4">
        <Skeleton className="size-16 shrink-0 rounded-full" />
        <div className="flex-1 space-y-2">
          <Skeleton className="h-6 w-56" />
          <Skeleton className="h-4 w-40" />
        </div>
      </div>
      <div aria-hidden="true" className="-mx-3 h-12 border-b border-zinc-200/60 bg-zinc-100 sm:-mx-6 dark:border-zinc-800/60 dark:bg-zinc-900">
        <div className="flex h-full items-center gap-6 px-3 sm:px-6">
          {["w-20", "w-24", "w-28"].map((w) => <Skeleton key={w} className={cn("h-4", w)} />)}
        </div>
      </div>
      <FormSectionsSkeleton label={label} sections={[9, 4, 4]} className="pb-12 pt-4" />
    </>
  );
}

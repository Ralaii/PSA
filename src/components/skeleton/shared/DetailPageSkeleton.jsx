// Detail page placeholder, shared by the project and job posting pages.
import { Skeleton } from "@/components/ui/skeleton";
import { cn } from "@/lib/utils";
import { Busy } from "./Busy";
import { widthAt } from "./widths";

/** Avatar/title header, a tab strip and a details card: project and job posting pages. */
export function DetailPageSkeleton({ label = "Loading…", tabs = 2, avatar = false }) {
  return (
    <Busy label={label} className="mx-4 mt-4 space-y-4">
      {/* toolbar row */}
      <div aria-hidden="true" className="flex justify-end gap-2">
        {Array.from({ length: 3 }, (_, i) => <Skeleton key={i} className="h-8 w-24 rounded-lg" />)}
      </div>

      <div aria-hidden="true" className="flex items-center gap-4">
        {avatar && <Skeleton className="size-16 shrink-0 rounded-full" />}
        <div className="flex-1 space-y-2">
          <Skeleton className="h-6 w-72 max-w-full" />
          <Skeleton className="h-4 w-48" />
        </div>
      </div>

      <div aria-hidden="true" className="flex gap-6 border-b border-zinc-200 px-4 pb-3 dark:border-zinc-800">
        {Array.from({ length: tabs }, (_, i) => <Skeleton key={i} className="h-4 w-20" />)}
      </div>

      <div aria-hidden="true" className="rounded-xl border border-zinc-200 bg-white p-6 dark:border-zinc-800 dark:bg-zinc-900">
        <div className="grid gap-x-8 gap-y-5 md:grid-cols-2">
          {Array.from({ length: 8 }, (_, i) => (
            <div key={i} className="space-y-2">
              <Skeleton className="h-3 w-24" />
              <Skeleton className={cn("h-4", widthAt(i))} />
            </div>
          ))}
        </div>
      </div>
    </Busy>
  );
}

// Detail page placeholder, shared by the project and job posting pages.
import Card from "@/components/ui/Card";
import { Toolbar } from "@/components/ui/Toolbar";
import { Skeleton } from "@/components/ui/skeleton";
import { cn } from "@/lib/utils";
import { Busy } from "./Busy";
import { widthAt } from "./widths";

/**
 * Laid out like the project and job posting pages: toolbar (back + actions), the header card
 * (icon, title, status line, the info stats strip), the tab bar and the first tab's details panel.
 * avatar: "square" (project) or "round" (job posting). actions: buttons in the toolbar's left group.
 */
export function DetailPageSkeleton({ label = "Loading…", tabs = 2, avatar = "square", actions = 3, stats = 4 }) {
  return (
    <Busy label={label}>
      <Toolbar
        left={
          <div aria-hidden="true" className="flex items-center gap-2">
            <Skeleton className="size-8 rounded-md" />
            <span className="mx-1 h-5 w-px bg-zinc-200 dark:bg-zinc-700" />
            {Array.from({ length: actions }, (_, i) => <Skeleton key={i} className="h-8 w-28 rounded-md" />)}
          </div>
        }
        right={<Skeleton aria-hidden="true" className="h-8 w-32 rounded-md" />}
      />

      <div aria-hidden="true" className="mx-4 mt-4">
        <Card>
          <div className="flex items-center gap-4 p-5">
            <Skeleton className={cn("shrink-0", avatar === "round" ? "size-16 rounded-full" : "size-14 rounded-xl")} />
            <div className="min-w-0 flex-1 space-y-2">
              <Skeleton className="h-3 w-20" />
              <Skeleton className="h-6 w-72 max-w-full" />
              <Skeleton className="h-5 w-40 rounded-full" />
            </div>
          </div>
          <div className={cn(
            "grid grid-cols-1 divide-y divide-zinc-200 border-t border-zinc-200 sm:grid-cols-2 sm:divide-x sm:divide-y-0 dark:divide-zinc-800 dark:border-zinc-800",
            stats === 5 ? "lg:grid-cols-5" : "lg:grid-cols-4",
          )}>
            {Array.from({ length: stats }, (_, i) => (
              <div key={i} className="flex items-center gap-3 px-5 py-4">
                <Skeleton className="size-10 shrink-0 rounded-lg" />
                <div className="min-w-0 flex-1 space-y-1.5">
                  <Skeleton className="h-3 w-16" />
                  <Skeleton className="h-4 w-24" />
                </div>
              </div>
            ))}
          </div>
        </Card>

        <div className="mt-4 flex gap-4 border-b border-zinc-200 px-2 dark:border-zinc-800">
          {Array.from({ length: tabs }, (_, i) => (
            <div key={i} className="px-3 py-3.5">
              <Skeleton className="h-4 w-24" />
            </div>
          ))}
        </div>

        <div className="pt-4">
          <div className="rounded-xl border border-zinc-200 bg-white dark:border-zinc-800 dark:bg-zinc-900">
            <div className="flex min-h-12 items-center border-b border-zinc-200 px-5 py-2.5 dark:border-zinc-800">
              <Skeleton className="h-4 w-32" />
            </div>
            <div className="grid gap-x-12 gap-y-5 p-5 md:grid-cols-2">
              {Array.from({ length: 6 }, (_, i) => (
                <div key={i} className="space-y-2">
                  <Skeleton className="h-3 w-24" />
                  <Skeleton className={cn("h-4", widthAt(i))} />
                </div>
              ))}
            </div>
          </div>
        </div>
      </div>
    </Busy>
  );
}

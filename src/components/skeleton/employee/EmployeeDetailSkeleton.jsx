import Card from "@/components/ui/Card";
import { Toolbar } from "@/components/ui/Toolbar";
import { Skeleton } from "@/components/ui/skeleton";
import { Busy } from "../shared/Busy";

const TAB_WIDTHS = ["w-14", "w-20", "w-16", "w-24", "w-16", "w-28", "w-14"];

/**
 * Employee Detail / My Profile while loading: the toolbar, the header card (avatar, name, the five
 * info stats), the tab bar and the General tab's first panel, laid out like the real page.
 */
export function EmployeeDetailSkeleton() {
  return (
    <Busy label="Loading employee…">
      <Toolbar
        left={
          <div aria-hidden="true" className="flex items-center gap-2">
            <Skeleton className="size-8 rounded-md" />
            <span className="mx-1 h-5 w-px bg-zinc-200 dark:bg-zinc-700" />
            <Skeleton className="h-8 w-32 rounded-md" />
            <Skeleton className="h-8 w-32 rounded-md" />
            <Skeleton className="h-8 w-32 rounded-md" />
          </div>
        }
        right={<Skeleton aria-hidden="true" className="h-8 w-28 rounded-md" />}
      />

      <div aria-hidden="true" className="mx-4 mt-4">
        {/* EmployeeHeaderSection */}
        <Card>
          <div className="flex items-center gap-4 p-5">
            <Skeleton className="size-14 shrink-0 rounded-full" />
            <div className="min-w-0 space-y-2">
              <Skeleton className="h-3 w-20" />
              <Skeleton className="h-6 w-56" />
              <div className="flex gap-2">
                <Skeleton className="h-5 w-20 rounded-full" />
                <Skeleton className="h-5 w-32" />
              </div>
            </div>
          </div>
          <div className="grid grid-cols-1 divide-y divide-zinc-200 border-t border-zinc-200 sm:grid-cols-2 sm:divide-x sm:divide-y-0 lg:grid-cols-5 dark:divide-zinc-800 dark:border-zinc-800">
            {Array.from({ length: 5 }, (_, i) => (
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

        {/* EmployeeDetailTabs */}
        <div className="mt-4 flex gap-4 overflow-hidden border-b border-zinc-200 px-2 dark:border-zinc-800">
          {TAB_WIDTHS.map((w, i) => (
            <div key={i} className="px-3 py-3.5">
              <Skeleton className={`h-4 ${w}`} />
            </div>
          ))}
        </div>

        {/* first panel of the General tab */}
        <div className="pt-4">
          <div className="rounded-xl border border-zinc-200 bg-white dark:border-zinc-800 dark:bg-zinc-900">
            <div className="flex min-h-12 items-center border-b border-zinc-200 px-5 py-2.5 dark:border-zinc-800">
              <Skeleton className="h-4 w-48" />
            </div>
            <div className="grid grid-cols-1 gap-x-8 gap-y-4 p-5 sm:grid-cols-2">
              {Array.from({ length: 8 }, (_, i) => (
                <div key={i} className="space-y-1.5">
                  <Skeleton className="h-3 w-24" />
                  <Skeleton className="h-4 w-2/3" />
                </div>
              ))}
            </div>
          </div>
        </div>
      </div>
    </Busy>
  );
}

import { Skeleton } from "@/components/ui/skeleton";
import { Busy } from "../shared/Busy";

/** Employee › Contracts while loading: the summary line, then contract cards like ContractCard. */
export function ContractsSkeleton({ cards = 2 }) {
  return (
    <Busy label="Loading contracts…" className="space-y-4">
      <div aria-hidden="true" className="flex flex-wrap items-center justify-between gap-3">
        <div className="space-y-2">
          <Skeleton className="h-4 w-64" />
          <Skeleton className="h-3 w-96 max-w-full" />
        </div>
        <Skeleton className="h-9 w-32 rounded-md" />
      </div>

      <ul aria-hidden="true" className="space-y-3">
        {Array.from({ length: cards }, (_, i) => (
          <li key={i} className="rounded-xl border border-zinc-200 p-4 dark:border-zinc-800">
            <div className="flex items-start justify-between gap-3">
              <div className="space-y-2">
                <Skeleton className="h-4 w-40" />
                <Skeleton className="h-3.5 w-56" />
              </div>
              <Skeleton className="h-5 w-16 rounded-full" />
            </div>
            <div className="mt-4 grid gap-x-6 gap-y-3 sm:grid-cols-2">
              <div className="space-y-1.5">
                <Skeleton className="h-3 w-24" />
                <Skeleton className="h-4 w-44" />
              </div>
              <div className="space-y-1.5 sm:col-span-2">
                <Skeleton className="h-3 w-16" />
                <Skeleton className="h-4 w-52" />
              </div>
            </div>
            <div className="mt-3 flex flex-wrap items-center justify-between gap-2 border-t border-zinc-100 pt-3 dark:border-zinc-800">
              <Skeleton className="h-7 w-28 rounded-md" />
              <div className="flex gap-2">
                <Skeleton className="h-7 w-24 rounded-md" />
                <Skeleton className="h-7 w-16 rounded-md" />
                <Skeleton className="h-7 w-32 rounded-md" />
              </div>
            </div>
          </li>
        ))}
      </ul>
    </Busy>
  );
}

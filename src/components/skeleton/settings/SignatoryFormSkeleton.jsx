// Settings › COE signatory.
import { Skeleton } from "@/components/ui/skeleton";
import { Busy } from "../shared/Busy";
import { FieldsSkeleton } from "../shared/FormSkeleton";

/**
 * Settings › COE signatory while loading, laid out like the tab: the section heading, then the card
 * with the fields (four in a grid, one full width, the save row) beside the certificate preview.
 */
export function SignatoryFormSkeleton({ label = "Loading signatory…" }) {
  return (
    <Busy label={label}>
      <div aria-hidden="true" className="mb-3 flex items-center gap-3">
        <Skeleton className="size-9 shrink-0 rounded-lg" />
        <div className="min-w-0 flex-1 space-y-1.5">
          <Skeleton className="h-5 w-36" />
          <Skeleton className="h-3.5 w-full max-w-xl" />
        </div>
      </div>
      <div aria-hidden="true" className="overflow-hidden rounded-xl border border-zinc-200 bg-white shadow-sm dark:border-zinc-800 dark:bg-zinc-900">
        <div className="grid gap-6 p-5 lg:grid-cols-[minmax(0,1fr)_minmax(0,22rem)]">
          <div className="space-y-4">
            <FieldsSkeleton fields={4} />
            <FieldsSkeleton fields={1} columns={1} />
            <div className="flex items-center justify-between gap-3 border-t border-zinc-200 pt-4 dark:border-zinc-800">
              <Skeleton className="h-3 w-40" />
              <div className="flex gap-2">
                <Skeleton className="h-9 w-20 rounded-md" />
                <Skeleton className="h-9 w-24 rounded-md" />
              </div>
            </div>
          </div>
          <div className="space-y-2">
            <Skeleton className="h-3 w-36" />
            <Skeleton className="h-48 w-full rounded-lg" />
          </div>
        </div>
      </div>
    </Busy>
  );
}

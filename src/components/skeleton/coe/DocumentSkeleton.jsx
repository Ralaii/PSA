// COE form: the PDF preview pane before the first preview renders.
import { Skeleton } from "@/components/ui/skeleton";
import { cn } from "@/lib/utils";
import { Busy } from "../shared/Busy";

/** A blank A4 page with text lines, while the first PDF preview renders. */
export function DocumentSkeleton({ label = "Generating preview…" }) {
  return (
    <Busy label={label} className="flex h-full items-start justify-center overflow-hidden p-6">
      <div aria-hidden="true" className="aspect-[210/297] w-full max-w-md space-y-3 rounded-sm bg-white p-8 shadow-md dark:bg-zinc-900">
        <div className="flex items-center justify-between">
          <Skeleton className="size-10 rounded-full" />
          <div className="flex flex-1 flex-col items-center gap-1.5 px-4">
            <Skeleton className="h-2.5 w-1/2" />
            <Skeleton className="h-3.5 w-3/4" />
            <Skeleton className="h-2.5 w-2/3" />
          </div>
          <Skeleton className="size-10 rounded-full" />
        </div>
        <Skeleton className="mx-auto !mt-8 h-5 w-1/3" />
        {Array.from({ length: 4 }, (_, i) => <Skeleton key={i} className={cn("h-2.5", i === 3 ? "w-2/3" : "w-full")} />)}
        <Skeleton className="!mt-5 h-16 w-full rounded" />
        {Array.from({ length: 3 }, (_, i) => <Skeleton key={i} className={cn("h-2.5", i === 2 ? "w-1/2" : "w-full")} />)}
        <div className="!mt-8 space-y-1.5">
          <Skeleton className="h-3 w-1/3" />
          <Skeleton className="h-2.5 w-1/4" />
          <Skeleton className="h-2.5 w-2/5" />
        </div>
      </div>
    </Busy>
  );
}

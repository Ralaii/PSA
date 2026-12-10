// Settings › COE signatory › Footer logos.
import { Skeleton } from "@/components/ui/skeleton";
import { cn } from "@/lib/utils";
import { Busy } from "../shared/Busy";
import { widthAt } from "../shared/widths";

/** Settings › Footer logos: logo thumbnail + name, then Make default and Delete. */
export function LogoListSkeleton({ label = "Loading logos…", rows = 2 }) {
  return (
    <Busy label={label} className="divide-y divide-zinc-200 dark:divide-zinc-800">
      {Array.from({ length: rows }, (_, i) => (
        <div key={i} aria-hidden="true" className="flex items-center gap-4 px-5 py-3">
          <Skeleton className="h-12 w-20 shrink-0 rounded" />
          <Skeleton className={cn("h-4", widthAt(i), "max-w-48")} />
          <Skeleton className="ml-auto h-7 w-28 shrink-0 rounded-md" />
          <Skeleton className="h-7 w-8 shrink-0 rounded-md" />
        </div>
      ))}
    </Busy>
  );
}

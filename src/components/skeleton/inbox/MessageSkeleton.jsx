// Inbox: an open message.
import { Skeleton } from "@/components/ui/skeleton";
import { cn } from "@/lib/utils";
import { Busy } from "../shared/Busy";

/** Inbox: subject, sender avatar + name/time, then body lines. */
export function MessageSkeleton({ label = "Loading message…" }) {
  return (
    <Busy label={label} className="space-y-5 px-4 py-6 sm:px-6">
      <Skeleton className="h-7 w-2/3" />
      <div className="flex items-center gap-3">
        <Skeleton className="size-10 rounded-full" />
        <div className="flex-1 space-y-2">
          <Skeleton className="h-4 w-32" />
          <Skeleton className="h-3 w-16" />
        </div>
      </div>
      <div className="space-y-2.5 pt-2">
        {["w-full", "w-full", "w-5/6", "w-2/3"].map((w, i) => <Skeleton key={i} className={cn("h-4", w)} />)}
      </div>
    </Busy>
  );
}

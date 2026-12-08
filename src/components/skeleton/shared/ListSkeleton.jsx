// List placeholder: notifications, positions, accounts, search results.
import { Skeleton } from "@/components/ui/skeleton";
import { cn } from "@/lib/utils";
import { Busy } from "./Busy";
import { widthAt } from "./widths";

/** Rows of [icon?] title + subtitle, for lists like notifications or positions. */
export function ListSkeleton({ label = "Loading…", rows = 5, icon = false, action = false, as = "div", className, rowClassName = "px-4 py-3" }) {
  const Item = as === "ul" ? "li" : "div";
  return (
    <Busy label={label} as={as} className={cn("divide-y divide-zinc-100 dark:divide-zinc-800", className)}>
      {Array.from({ length: rows }, (_, i) => (
        <Item key={i} aria-hidden="true" className={cn("flex items-center gap-3", rowClassName)}>
          {icon && <Skeleton className="size-9 shrink-0 rounded-full" />}
          <div className="min-w-0 flex-1 space-y-2">
            <Skeleton className={cn("h-4", widthAt(i))} />
            <Skeleton className="h-3 w-1/3" />
          </div>
          {action && <Skeleton className="size-7 shrink-0 rounded-md" />}
        </Item>
      ))}
    </Busy>
  );
}

// List placeholder: notifications, positions, accounts, search results.
import { Skeleton } from "@/components/ui/skeleton";
import { cn } from "@/lib/utils";
import { Busy } from "./Busy";
import { widthAt } from "./widths";

/**
 * Rows of [checkbox?] [icon?] title + subtitle(s) [trailing…] [actions?], shaped like the real list rows.
 *   check    a leading checkbox
 *   icon     true = round icon (size-9), "square" = rounded tile (size-9)
 *   lines    text lines: 1 (title only), 2 (title + subtitle) or 3 (title + text + small meta)
 *   trailing extra placeholders after the text, as classes (e.g. a badge "h-5 w-16 rounded-full")
 *   action   true or a number: that many icon buttons (size-8) at the end
 */
export function ListSkeleton({
  label = "Loading…",
  rows = 5,
  check = false,
  icon = false,
  lines = 2,
  trailing = [],
  action = false,
  as = "div",
  className,
  rowClassName = "px-4 py-3",
}) {
  const Item = as === "ul" ? "li" : "div";
  const actions = action === true ? 1 : Number(action) || 0;
  return (
    <Busy label={label} as={as} className={cn("divide-y divide-zinc-100 dark:divide-zinc-800", className)}>
      {Array.from({ length: rows }, (_, i) => (
        <Item key={i} aria-hidden="true" className={cn("flex items-center gap-3", rowClassName)}>
          {check && <Skeleton className="size-4 shrink-0 rounded" />}
          {icon && <Skeleton className={cn("size-9 shrink-0", icon === "square" ? "rounded-lg" : "rounded-full")} />}
          <div className="min-w-0 flex-1 space-y-2">
            <Skeleton className={cn("h-4", widthAt(i))} />
            {lines >= 3 && <Skeleton className={cn("h-3.5", widthAt(i + 2))} />}
            {lines >= 2 && <Skeleton className="h-3 w-1/3" />}
          </div>
          {trailing.map((cls, t) => <Skeleton key={t} className={cn("shrink-0", cls)} />)}
          {Array.from({ length: actions }, (_, a) => <Skeleton key={`a${a}`} className="size-8 shrink-0 rounded-md" />)}
        </Item>
      ))}
    </Busy>
  );
}

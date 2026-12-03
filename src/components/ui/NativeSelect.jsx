import { ChevronDown } from "lucide-react";
import { cn } from "@/lib/utils";

const base =
  "h-11 w-full appearance-none rounded-lg border border-input bg-transparent pl-3 pr-10 text-sm outline-none focus-visible:border-ring focus-visible:ring-3 focus-visible:ring-ring/50 dark:bg-input/30 dark:[color-scheme:dark] dark:[&>option]:bg-zinc-900";

export function NativeSelect({ className, children, ref, ...props }) {
  return (
    <div className="relative">
      <select ref={ref} className={cn(base, className)} {...props}>
        {children}
      </select>
      <ChevronDown className="pointer-events-none absolute right-3 top-1/2 size-4 -translate-y-1/2 text-muted-foreground" />
    </div>
  );
}
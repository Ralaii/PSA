// Pill tabs: no track behind them, the active tab gets a soft filled background.
export const pillTabClass = [
  "h-auto flex-none cursor-pointer rounded-lg border-0 px-4 py-2 text-sm font-medium shadow-none",
  "text-zinc-500 hover:text-zinc-900 dark:text-zinc-400 dark:hover:text-zinc-100",
  "data-active:bg-zinc-200 data-active:text-zinc-900 data-active:shadow-none",
  "dark:data-active:bg-zinc-800 dark:data-active:text-white",
].join(" ");

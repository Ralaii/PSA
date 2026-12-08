export const STATUS_STYLES = {
  PLANNING: "bg-muted text-muted-foreground border-border",
  PENDING:
    "bg-amber-50 text-amber-700 border-amber-200 dark:bg-amber-500/10 dark:text-amber-300 dark:border-amber-500/25",
  IN_PROGRESS:
    "bg-blue-50 text-blue-700 border-blue-200 dark:bg-blue-500/10 dark:text-blue-300 dark:border-blue-500/25",
  ON_HOLD:
    "bg-orange-50 text-orange-700 border-orange-200 dark:bg-orange-500/10 dark:text-orange-300 dark:border-orange-500/25",
  COMPLETED:
    "bg-emerald-50 text-emerald-700 border-emerald-200 dark:bg-emerald-500/10 dark:text-emerald-300 dark:border-emerald-500/25",
  CANCELLED:
    "bg-red-50 text-red-700 border-red-200 dark:bg-red-500/10 dark:text-red-300 dark:border-red-500/25",
};

export const STATUS_DOT = {
  PLANNING: "bg-zinc-400",
  PENDING: "bg-amber-500",
  IN_PROGRESS: "bg-blue-500",
  ON_HOLD: "bg-orange-500",
  COMPLETED: "bg-emerald-500",
  CANCELLED: "bg-red-500",
};

export const STATUS_LABEL = {
  PLANNING: "Planning",
  PENDING: "Pending",
  IN_PROGRESS: "Ongoing",
  ON_HOLD: "On hold",
  COMPLETED: "Completed",
  CANCELLED: "Cancelled",
};

// A project in one of these is finished, so a passed end date isn't "overdue".
export const CLOSED_STATUSES = new Set(["COMPLETED", "CANCELLED"]);

export const STATUS_TABS = [
  { value: "ALL", label: "All" },
  ...Object.entries(STATUS_LABEL).map(([value, label]) => ({ value, label })),
];

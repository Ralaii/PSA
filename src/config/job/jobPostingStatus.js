export const POSTING_TABS = [
  { value: "ALL", label: "All" },
  { value: "DRAFT", label: "Draft" },
  { value: "POSTED", label: "Posted" },
  { value: "CLOSED", label: "Closed" },
];

export const POSTING_BADGE = {
  DRAFT: "bg-zinc-200 text-zinc-700 dark:bg-zinc-800 dark:text-zinc-300",
  POSTED: "bg-emerald-100 text-emerald-700 dark:bg-emerald-950 dark:text-emerald-400",
  CLOSED: "bg-red-100 text-red-700 dark:bg-red-950 dark:text-red-400",
};

const fmt = new Intl.DateTimeFormat("en-US", { month: "short", day: "numeric", year: "numeric" });

// postedAt is an ISO instant; startsAt/closesAt are date-only ("2026-12-20")
export function formatDate(value) {
  if (!value) return "—";
  const d = new Date(value.length === 10 ? `${value}T00:00:00` : value);
  return fmt.format(d);
}

export const POSTING_LABELS = Object.fromEntries(
  POSTING_TABS.filter((t) => t.value !== "ALL").map((t) => [t.value, t.label])
);

export const APPLICATION_STATUS_LABELS = {
  SUBMITTED: "Submitted",
  UNDER_REVIEW: "Under review",
  INTERVIEW: "Interview",
  OFFERED: "Offered",
  HIRED: "Hired",
  REJECTED: "Rejected",
  WITHDRAWN: "Withdrawn",
};

export const JOB_APPLICATION_STATUS_STYLES = {
  SUBMITTED: "bg-zinc-100 text-zinc-700 dark:bg-zinc-800 dark:text-zinc-300",
  UNDER_REVIEW: "bg-blue-100 text-blue-700 dark:bg-blue-500/15 dark:text-blue-300",
  INTERVIEW: "bg-amber-100 text-amber-700 dark:bg-amber-500/15 dark:text-amber-300",
  OFFERED: "bg-violet-100 text-violet-700 dark:bg-violet-500/15 dark:text-violet-300",
  HIRED: "bg-green-100 text-green-700 dark:bg-green-500/15 dark:text-green-300",
  REJECTED: "bg-red-100 text-red-700 dark:bg-red-500/15 dark:text-red-300",
  WITHDRAWN: "bg-zinc-100 text-zinc-500 dark:bg-zinc-800 dark:text-zinc-500",
};

export const APPLICATION_STATUS_ORDER = [
  "SUBMITTED", "UNDER_REVIEW", "INTERVIEW", "OFFERED", "HIRED", "REJECTED", "WITHDRAWN",
];
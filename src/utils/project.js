import { CLOSED_STATUSES } from "@/config/projectStatus";

export function todayISO() {
  const d = new Date();
  const mm = String(d.getMonth() + 1).padStart(2, "0");
  const dd = String(d.getDate()).padStart(2, "0");
  return `${d.getFullYear()}-${mm}-${dd}`;
}

export function isFormerMember(member, today = todayISO()) {
  return !!member.endDate && member.endDate <= today;
}

const DAY_MS = 86_400_000;
const toUTC = (iso) => {
  const [y, m, d] = String(iso).slice(0, 10).split("-").map(Number);
  return Date.UTC(y, m - 1, d);
};
const daysBetween = (from, to) => Math.round((toUTC(to) - toUTC(from)) / DAY_MS);

/** "12 days", "5 months", "1.5 years" */
export function formatSpan(days) {
  const n = Math.abs(days);
  const plural = (v, word) => `${v} ${word}${v === 1 ? "" : "s"}`;
  if (n < 60) return plural(n, "day");
  if (n < 730) return plural(Math.round(n / 30.4), "month");
  return plural(Math.round((n / 365) * 10) / 10, "year");
}

/**
 * Where a project is on its schedule, from its dates and status.
 * Dates are "YYYY-MM-DD" strings. Returns null when there's no start date.
 */
export function getTimeline({ startDate, endDate, status }, today = todayISO()) {
  if (!startDate) return null;

  const closed = CLOSED_STATUSES.has(status);
  const notStarted = startDate > today;
  const elapsed = daysBetween(startDate, today);
  const total = endDate ? daysBetween(startDate, endDate) : null;
  const remaining = endDate ? daysBetween(today, endDate) : null;
  const overdue = !closed && remaining != null && remaining < 0;

  let percent = null;
  if (total != null && total <= 0) {
    percent = elapsed >= 0 ? 100 : 0;
  } else if (total != null) {
    percent = Math.min(100, Math.max(0, Math.round((elapsed / total) * 100)));
  }

  return { closed, notStarted, elapsed, total, remaining, overdue, percent };
}

/** One short line for a timeline: "3 months left", "12 days overdue", … */
export function describeTimeline(t) {
  if (!t) return "No schedule";
  if (t.closed) return t.total != null ? `${formatSpan(t.total)} planned` : "No end date";
  if (t.notStarted) return `Starts in ${formatSpan(t.elapsed)}`;
  if (t.remaining == null) return `Running ${formatSpan(t.elapsed)}, no end date`;
  if (t.overdue) return `${formatSpan(t.remaining)} overdue`;
  if (t.remaining === 0) return "Due today";
  return `${formatSpan(t.remaining)} left`;
}

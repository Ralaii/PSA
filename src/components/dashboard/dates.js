// Date helpers for the Dashboard. Dates arrive as "YYYY-MM-DD" and are read as local days.

export function parseDay(value) {
  if (!value) return null;
  const [y, m, d] = String(value).slice(0, 10).split("-").map(Number);
  return y && m && d ? new Date(y, m - 1, d) : null;
}

/** Days from `today` to `day`; negative when `day` has passed. */
export function daysUntil(day, today) {
  if (!day || !today) return null;
  return Math.round((day - today) / 86_400_000);
}

export function formatShortDate(day) {
  return day?.toLocaleDateString("en-US", { month: "short", day: "numeric", year: "numeric" }) ?? "—";
}

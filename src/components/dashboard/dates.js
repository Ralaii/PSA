// Date helpers for the Dashboard. Dates arrive as "YYYY-MM-DD" and are read as local days.

export function parseDay(value) {
  if (!value) return null;
  const [y, m, d] = String(value).slice(0, 10).split("-").map(Number);
  return y && m && d ? new Date(y, m - 1, d) : null;
}

/** Whole months between two days, e.g. 152 for 12 yr 8 mo. */
export function monthsBetween(from, to) {
  if (!from || !to) return 0;
  let months = (to.getFullYear() - from.getFullYear()) * 12 + (to.getMonth() - from.getMonth());
  if (to.getDate() < from.getDate()) months -= 1;
  return Math.max(0, months);
}

export function formatTenure(months) {
  const y = Math.floor(months / 12);
  const m = months % 12;
  if (y === 0 && m === 0) return "< 1 mo";
  if (y === 0) return `${m} mo`;
  if (m === 0) return `${y} yr`;
  return `${y} yr ${m} mo`;
}

/** Days from `today` to `day`; negative when `day` has passed. */
export function daysUntil(day, today) {
  if (!day || !today) return null;
  return Math.round((day - today) / 86_400_000);
}

export function formatShortDate(day) {
  return day?.toLocaleDateString("en-US", { month: "short", day: "numeric", year: "numeric" }) ?? "—";
}

import { todayISO } from "@/utils/project";

/** Time between two "YYYY-MM-DD" dates as "2 yrs 3 mos", or null without a start. */
export function formatTenure(from, to = todayISO()) {
  if (!from || from > to) return null;
  const [fy, fm, fd] = from.slice(0, 10).split("-").map(Number);
  const [ty, tm, td] = to.slice(0, 10).split("-").map(Number);

  let months = (ty - fy) * 12 + (tm - fm);
  if (td < fd) months -= 1;
  if (months < 1) return "Less than a month";

  const years = Math.floor(months / 12);
  const rest = months % 12;
  const part = (n, word) => (n ? `${n} ${word}${n === 1 ? "" : "s"}` : "");
  return [part(years, "yr"), part(rest, "mo")].filter(Boolean).join(" ");
}

/** Joins the non-empty parts of an address into one line. */
export function formatAddress(a) {
  return [a.houseNum, a.street, a.subdivision, a.barangay, a.cityMunicipality, a.province, a.postalCode]
    .map((p) => p?.trim())
    .filter(Boolean)
    .join(", ");
}

const plural = (n, word) => `${n} ${word}${n === 1 ? "" : "s"}`;

/**
 * Length of service from the server: exact inclusive days of every contract and extension,
 * shown at 30 days to a month and 12 months to a year, e.g. "4 years, 10 months, 6 days".
 */
export function formatServiceLength(s, { short = false } = {}) {
  if (!s || !s.days) return null;
  const parts = short
    ? [s.years && `${s.years} yr`, s.months && `${s.months} mo`, s.remainingDays && `${s.remainingDays} d`]
    : [s.years && plural(s.years, "year"), s.months && plural(s.months, "month"), s.remainingDays && plural(s.remainingDays, "day")];
  return parts.filter(Boolean).join(short ? " " : ", ");
}

/** Joins the non-empty parts of an address into one line. */
export function formatAddress(a) {
  return [a.houseNum, a.street, a.subdivision, a.barangay, a.cityMunicipality, a.province, a.postalCode]
    .map((p) => p?.trim())
    .filter(Boolean)
    .join(", ");
}

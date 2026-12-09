import { MAX_UPLOAD_BYTES } from "@/config/documentTypes";
import { formatDate } from "@/lib/format";

export const CATEGORY_OPTIONS = [
  { value: "CONTRACTUAL", label: "Contractual" },
  { value: "PROBATIONARY", label: "Probationary" },
  { value: "REGULAR", label: "Regular" },
  { value: "INTERN", label: "Intern" },
];

export const STATUS_LABEL = { ACTIVE: "Active", END_OF_CONTRACT: "End of Contract" };

export const STATUS_CLS = {
  ACTIVE: "bg-emerald-50 text-emerald-700 dark:bg-emerald-950/50 dark:text-emerald-300",
  END_OF_CONTRACT: "bg-zinc-100 text-zinc-600 dark:bg-zinc-800 dark:text-zinc-300",
};

export function period(start, end) {
  return `${formatDate(start) ?? "—"} – ${end ? formatDate(end) : "no end date"}`;
}

/** yyyy-mm-dd plus n days, in local time. */
export function addDays(iso, n) {
  if (!iso) return "";
  const [y, m, d] = iso.split("-").map(Number);
  const date = new Date(y, m - 1, d + n);
  const pad = (v) => String(v).padStart(2, "0");
  return `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())}`;
}

export function pdfProblem(file) {
  if (!file) return "Choose the contract file.";
  const pdf = file.type === "application/pdf" || /\.pdf$/i.test(file.name);
  if (!pdf) return "Only PDF files can be uploaded.";
  if (file.size > MAX_UPLOAD_BYTES) return "That file is over 5 MB.";
  return null;
}

import { formatDate } from "@/lib/format";

/** Columns of a survey contact list, shared by the screen, the printout and the CSV. */
export const CONTACT_COLUMNS = [
  { key: "no", label: "#" },
  { key: "name", label: "Name" },
  { key: "employeeNumber", label: "Employee No." },
  { key: "surveyPosition", label: "Position in survey" },
  { key: "mobile", label: "Mobile no." },
  { key: "telephone", label: "Telephone no." },
  { key: "email", label: "Email" },
  { key: "address", label: "Address" },
  { key: "period", label: "Assignment" },
];

export const contactName = (r) =>
  [`${r.lastName ?? ""},`, r.firstName, r.middleName ? `${r.middleName.charAt(0)}.` : null, r.suffix]
    .filter(Boolean)
    .join(" ");

const period = (r) =>
  [formatDate(r.startDate) ?? "?", formatDate(r.endDate) ?? "ongoing"].join(" – ") + (r.current ? "" : " (former)");

/** One row as text, in CONTACT_COLUMNS order. */
export function contactCells(r, index) {
  return {
    no: String(index + 1),
    name: contactName(r),
    employeeNumber: r.employeeNumber ?? "",
    surveyPosition: r.surveyPosition ?? "",
    mobile: r.mobile ?? "",
    telephone: r.telephone ?? "",
    email: r.email ?? "",
    address: r.address ?? "",
    period: period(r),
  };
}

const csvValue = (v) => (/[",\r\n]/.test(v) ? `"${v.replaceAll('"', '""')}"` : v);

const fileSafe = (s) => s.replace(/[\\/:*?"<>|]+/g, "_").trim();

/** Saves the list as a CSV that Excel opens with ñ and é intact. */
export function downloadContactCsv(list) {
  const lines = [CONTACT_COLUMNS.map((c) => c.label)];
  list.rows.forEach((r, i) => {
    const cells = contactCells(r, i);
    lines.push(CONTACT_COLUMNS.map((c) => cells[c.key]));
  });
  const csv = "﻿" + lines.map((l) => l.map(csvValue).join(",")).join("\r\n") + "\r\n";
  const url = URL.createObjectURL(new Blob([csv], { type: "text/csv;charset=utf-8" }));
  const a = document.createElement("a");
  a.href = url;
  a.download = `${fileSafe(`Contact list - ${list.projectNumber ? list.projectNumber + " " : ""}${list.name}`)}.csv`;
  document.body.appendChild(a);
  a.click();
  a.remove();
  setTimeout(() => URL.revokeObjectURL(url), 60_000);
}

const html = (s) =>
  String(s ?? "").replaceAll("&", "&amp;").replaceAll("<", "&lt;").replaceAll(">", "&gt;").replaceAll('"', "&quot;");

/**
 * Writes a plain, printer-friendly page of the list into `win` and opens the print dialog
 * (Save as PDF works too). The window is opened by the click itself so pop-up blockers allow it.
 */
export function printContactList(list, win) {
  const dates = [formatDate(list.startDate), formatDate(list.endDate)].filter(Boolean).join(" – ");
  const today = new Date().toLocaleDateString("en-US", { month: "long", day: "numeric", year: "numeric" });
  const body = list.rows
    .map((r, i) => {
      const cells = contactCells(r, i);
      return `<tr>${CONTACT_COLUMNS.map((c) => `<td>${html(cells[c.key])}</td>`).join("")}</tr>`;
    })
    .join("");
  win.document.write(`<!DOCTYPE html><html><head><meta charset="utf-8">
<title>Contact list - ${html(list.name)}</title>
<style>
  @page { size: A4 landscape; margin: 12mm; }
  body { font: 11px/1.4 Arial, Helvetica, sans-serif; color: #111; margin: 0; }
  h1 { font-size: 16px; margin: 0 0 2px; }
  p.meta { margin: 0 0 10px; color: #444; }
  table { width: 100%; border-collapse: collapse; }
  th, td { border: 1px solid #999; padding: 4px 6px; text-align: left; vertical-align: top; }
  th { background: #eee; }
  thead { display: table-header-group; }
  tr { page-break-inside: avoid; }
  td:first-child, th:first-child { width: 24px; text-align: right; }
  p.note { margin-top: 10px; color: #555; font-size: 10px; }
</style></head><body>
<h1>Contact list: ${html(list.name)}</h1>
<p class="meta">${html([list.projectNumber, dates, `${list.rows.length} ${list.rows.length === 1 ? "member" : "members"}`, `printed ${today}`].filter(Boolean).join(" · "))}</p>
<table><thead><tr>${CONTACT_COLUMNS.map((c) => `<th>${html(c.label)}</th>`).join("")}</tr></thead>
<tbody>${body || `<tr><td colspan="${CONTACT_COLUMNS.length}">No members.</td></tr>`}</tbody></table>
<p class="note">Contains personal contact details. Handle and dispose of this printout properly.</p>
</body></html>`);
  win.document.close();
  win.focus();
  win.print();
}

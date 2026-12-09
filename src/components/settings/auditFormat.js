import { ROLE_LABEL } from "@/config/constant/role";
// Turns audit_logs rows into sentences for Settings > Audit trail.
// Actions and record types mirror the backend's AuditAction enum and entityType strings.

export const ACTION_OPTIONS = [
  { value: "CREATE", label: "Created" },
  { value: "UPDATE", label: "Updated" },
  { value: "GENERATE", label: "Generated" },
  { value: "SUBMIT", label: "Submitted" },
  { value: "DOWNLOAD", label: "Downloaded" },
  { value: "VIEW", label: "Viewed" },
  { value: "TRASH", label: "Moved to trash" },
  { value: "RESTORE", label: "Restored" },
  { value: "DELETE", label: "Deleted" },
  { value: "PURGE", label: "Permanently deleted" },
];

export const TYPE_OPTIONS = [
  { value: "EMPLOYEE", label: "Employees" },
  { value: "COE", label: "COEs" },
  { value: "COE_REQUEST", label: "COE requests" },
  { value: "SURVEY_CONTACT_LIST", label: "Survey contact lists" },
  { value: "DOCUMENT", label: "Documents" },
  { value: "POSITION", label: "Positions" },
  { value: "BRANCH", label: "Branches" },
  { value: "APPLICATION", label: "Applications" },
  { value: "COE_SETTINGS", label: "COE signatory" },
  { value: "COE_FOOTER_LOGO", label: "COE footer logos" },
  { value: "ACCOUNT", label: "Accounts" },
  { value: "BACKUP", label: "Backups" },
];

const VERB = Object.fromEntries(ACTION_OPTIONS.map((o) => [o.value, o.label]));

const NOUN = {
  EMPLOYEE: "employee",
  COE: "COE",
  COE_REQUEST: "a COE request",
  SURVEY_CONTACT_LIST: "a survey contact list",
  DOCUMENT: "document",
  POSITION: "position",
  BRANCH: "branch",
  APPLICATION: "application",
  COE_SETTINGS: "the COE signatory",
  COE_FOOTER_LOGO: "a COE footer logo",
  ACCOUNT: "account",
  BACKUP: "a backup",
};

// Tone for the small action badge.
export const ACTION_TONE = {
  CREATE: "green",
  GENERATE: "blue",
  SUBMIT: "blue",
  UPDATE: "amber",
  RESTORE: "green",
  TRASH: "red",
  DELETE: "red",
  PURGE: "red",
};

const FIELD_LABEL = {
  firstName: "First name", lastName: "Last name", middleName: "Middle name",
  birthDate: "Birth date", civilStatus: "Civil status", phoneNum: "Mobile",
  telephoneNum: "Telephone", pagibigNum: "Pag-IBIG MID", philhealthNum: "PhilHealth PIN",
  philsysNum: "PhilSys number", tinNum: "TIN", branchId: "Branch", branchName: "Branch",
  hireDate: "Hire date", employeeNumber: "Employee number", coeNumber: "COE number",
  referenceNumber: "Reference number", signatoryName: "Signatory name",
  signatoryPosition: "Position title", signatoryDesignation: "Designation",
  officeName: "Office", issuePlace: "Place of issue", contractStart: "Contract start",
  contractEnd: "Contract end",
};

export const fieldLabel = (key) =>
  FIELD_LABEL[key] ??
  key.replace(/([A-Z])/g, " $1").replace(/^./, (c) => c.toUpperCase());

// A changes value is either plain ("test") or a diff ({ from, to }); use the newest.
const latest = (v) => (v && typeof v === "object" ? v.to ?? v.from : v);

/** The record the row is about, falling back to what the log itself saved (e.g. a deleted position). */
function targetOf(log) {
  const c = log.changes ?? {};
  return log.target ?? latest(c.employeeNumber) ?? latest(c.name) ?? latest(c.username) ?? null;
}

/** e.g. "Generated COE-2026-0041 for E-001 · Juan Dela Cruz" */
export function describe(log) {
  const verb = VERB[log.action] ?? log.action.toLowerCase();
  const c = log.changes ?? {};
  const target = targetOf(log);

  if (log.entityType === "COE" && log.action === "GENERATE") {
    const coe = c.coeNumber ? `COE-${c.coeNumber}` : "a COE";
    return target ? `${verb} ${coe} for ${target}` : `${verb} ${coe}`;
  }
  if (log.entityType === "COE_REQUEST") {
    const coe = c.coeNumber ? `COE-${c.coeNumber}` : "a COE";
    const what = log.action === "DELETE" ? `Removed the request log entry for ${coe}` : `Logged a request for ${coe}`;
    return target ? `${what} for ${target}` : what;
  }
  if (log.entityType === "SURVEY_CONTACT_LIST") {
    const survey = c.name ? `the contact list of ${c.name}` : "a survey contact list";
    const people = c.people ? ` (${c.people} ${c.people === "1" ? "person" : "people"})` : "";
    return c.format === "PRINT" ? `Printed ${survey}${people}` : `Downloaded ${survey} for Excel${people}`;
  }
  if (log.entityType === "COE_SETTINGS") return `${verb} the COE signatory`;
  if (log.entityType === "COE_FOOTER_LOGO") {
    const name = c.name ? `"${c.name}"` : "a footer logo";
    if (log.action === "UPDATE" && c.isDefault) return `Made ${name} the default COE footer logo`;
    return `${verb} COE footer logo ${name}`;
  }
  if (log.entityType === "BACKUP") return `${verb} a backup`;
  if (log.entityType === "ACCOUNT" && log.action === "UPDATE") {
    const who = target ?? "an account";
    if (c.role?.to === "SUPERADMIN") return `Made ${who} the Super Admin`;
    if (c.role?.to) return `Changed ${who}'s role to ${ROLE_LABEL[c.role.to] ?? c.role.to}`;
    if (c.status?.to === "SUSPENDED") return `Disabled ${who}`;
    if (c.status?.to === "ACTIVE") return `Enabled ${who}`;
    if (c.status?.to === "PENDING") return `Sent ${who}'s sign-up back to awaiting approval`;
  }

  const noun = NOUN[log.entityType] ?? log.entityType?.toLowerCase() ?? "record";
  if (log.entityType === "POSITION" && log.action === "UPDATE" && c.name?.from) {
    return `Renamed position ${c.name.from} to ${c.name.to}`;
  }
  if (log.entityType === "BRANCH" && log.action === "UPDATE") {
    if (c.active?.to === "false") return `Deactivated branch ${target ?? ""}`.trim();
    if (c.active?.to === "true") return `Reactivated branch ${target ?? ""}`.trim();
    if (c.name?.from) return `Renamed branch ${c.name.from} to ${c.name.to}`;
  }
  if (!target) return `${verb} ${noun}${log.entityId ? " (no longer exists)" : ""}`;
  return `${verb} ${noun} ${target}`;
}

/** Short extra line under the sentence, e.g. "3 fields changed". */
export function summary(log) {
  if (log.action !== "UPDATE" || !log.changes || ["POSITION", "ACCOUNT"].includes(log.entityType)) return null;
  const n = Object.keys(log.changes).length;
  return n ? `${n} ${n === 1 ? "field" : "fields"} changed` : null;
}

/**
 * Rows for the details panel.
 * UPDATE: [{ label, from, to }] (masked fields come as "changed" with no values)
 * other:  [{ label, value }]
 */
export function detailRows(log) {
  const c = log.changes ?? {};
  return Object.entries(c).map(([key, v]) => {
    if (v && typeof v === "object" && ("from" in v || "to" in v)) {
      return { key, label: fieldLabel(key), from: v.from, to: v.to };
    }
    if (log.action === "UPDATE" && v === "changed") {
      return { key, label: fieldLabel(key), masked: true };
    }
    return { key, label: fieldLabel(key), value: v };
  });
}

const sameYear = (d) => d.getFullYear() === new Date().getFullYear();

export const formatWhen = (iso) => {
  const d = new Date(iso);
  return d.toLocaleString("en-US", {
    month: "short",
    day: "numeric",
    ...(sameYear(d) ? {} : { year: "numeric" }),
    hour: "numeric",
    minute: "2-digit",
  });
};

export const formatWhenFull = (iso) =>
  new Date(iso).toLocaleString("en-US", { dateStyle: "full", timeStyle: "medium" });

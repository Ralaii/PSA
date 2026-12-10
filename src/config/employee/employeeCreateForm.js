// Add Employee form. Reuses the edit page's sections and rules; differences:
//  - employee number, position and contract dates are set here (read-only on edit)
//  - email and department are optional, same as the backend's CreateEmployeeRequest
import { rules as editRules } from "@/config/employee/employeeEditFormRule";
import { EDIT_SECTIONS } from "@/config/employee/employeeEditSections";

export const CREATE_SECTIONS = EDIT_SECTIONS.map((s) =>
  s.value === "employment"
    ? { ...s, description: "Employee number, position, branch and the first contract." }
    : s.value === "ids"
      ? { ...s, description: "Optional. Leave a field empty if the employee has no number yet." }
      : s
);

export const CREATE_TAB_FIELDS = {
  general:    ["firstName", "lastName", "middleName", "birthDate", "gender", "civilStatus", "email", "phoneNum", "telephoneNum"],
  // contractFile: the scanned first contract (a File); uploaded after the employee is created, not sent in the body
  employment: ["employeeNumber", "positionId", "department", "branchId", "hireDate", "contractStartDate", "contractEndDate", "contractFile"],
  ids:        ["pagibigNum", "philhealthNum", "philsysNum", "tinNum"],
};

export const EMPTY_CREATE_VALUES = Object.fromEntries(
  Object.values(CREATE_TAB_FIELDS).flat().map((f) => [f, ""])
);

const required = (label) => ({
  validate: (v) => (v && String(v).trim() ? true : `${label} is required`),
});

export const createRules = {
  ...editRules,
  email: { pattern: editRules.email.pattern },
  department: { maxLength: { value: 255, message: "Too long" } },
  employeeNumber: {
    ...required("Employee number"),
    maxLength: { value: 50, message: "Employee number is too long" },
  },
  positionId: required("Position"),
  hireDate: {
    ...required("Hire date"),
    deps: ["contractStartDate", "contractEndDate"],
  },
  contractStartDate: {
    deps: ["contractEndDate"],
    validate: (v, values) =>
      !v || !values.hireDate || v >= values.hireDate || "Contract start can't be before the hire date",
  },
  contractEndDate: {
    validate: (v, values) => {
      const start = values.contractStartDate || values.hireDate;
      return !v || !start || v >= start || "Contract end must be on or after the start date";
    },
  },
};

// Trimmed values; empty fields are left out so the backend stores null.
export function buildCreateBody(values) {
  const body = {};
  for (const [key, raw] of Object.entries(values)) {
    const v = typeof raw === "string" ? raw.trim() : raw;
    if (v) body[key] = v;
  }
  return body;
}

// 409 messages from EmployeeCreateService -> the field to mark.
export function conflictField(message = "") {
  if (/employee number/i.test(message)) return "employeeNumber";
  if (/email/i.test(message)) return "email";
  return null;
}

export const sectionOf = (field) =>
  Object.keys(CREATE_TAB_FIELDS).find((t) => CREATE_TAB_FIELDS[t].includes(field));

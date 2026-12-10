const NEUTRAL = "bg-zinc-200 text-zinc-600 dark:bg-zinc-700 dark:text-zinc-300";

// Keys match the backend EmploymentStatus enum. Only Employed and End of Contract are in use
// (SELECTABLE_STATUSES); the others stay so older records still show a proper badge.
export const EMPLOYEE_STATUS = {
  EMPLOYED: {
    label: "Employed",
    cls: "bg-green-100 text-green-700 dark:bg-green-500/15 dark:text-green-400",
  },
  ON_LEAVE: {
    label: "On leave",
    cls: "bg-sky-100 text-sky-700 dark:bg-sky-500/15 dark:text-sky-400",
  },
  SUSPENDED: {
    label: "Suspended",
    cls: "bg-amber-100 text-amber-700 dark:bg-amber-500/15 dark:text-amber-400",
  },
  RESIGNED: {
    label: "Resigned",
    cls: NEUTRAL,
  },
  TERMINATED: {
    label: "Terminated",
    cls: "bg-red-100 text-red-700 dark:bg-red-500/15 dark:text-red-400",
  },
  END_OF_CONTRACT: {
    label: "End of Contract",
    cls: NEUTRAL,
  },
  RETIRED: {
    label: "Retired",
    cls: NEUTRAL,
  },
};

// The statuses offered in filters and inputs.
export const SELECTABLE_STATUSES = ["EMPLOYED", "END_OF_CONTRACT"];

export const EMPLOYEE_STATUS_FILTERS = [
  { value: "ALL", label: "All" },
  ...SELECTABLE_STATUSES.map((value) => ({ value, label: EMPLOYEE_STATUS[value].label })),
];

// Label for the separation date, by status. Statuses without one aren't separated.
export const SEPARATION_LABEL = {
  RESIGNED: "Date resigned",
  TERMINATED: "Date terminated",
  END_OF_CONTRACT: "Contract ended",
  RETIRED: "Date retired",
};

export const PROJECT_STATUS = {
  PLANNING: {
    label: "Planning",
    cls: "bg-purple-100 text-purple-700 dark:bg-purple-500/15 dark:text-purple-400",
  },
  PENDING: {
    label: "Pending",
    cls: "bg-sky-100 text-sky-700 dark:bg-sky-500/15 dark:text-sky-400",
  },
  IN_PROGRESS: {
    label: "In progress",
    cls: "bg-blue-100 text-blue-700 dark:bg-blue-500/15 dark:text-blue-400",
  },
  ON_HOLD: {
    label: "On hold",
    cls: "bg-amber-100 text-amber-700 dark:bg-amber-500/15 dark:text-amber-400",
  },
  COMPLETED: {
    label: "Completed",
    cls: "bg-green-100 text-green-700 dark:bg-green-500/15 dark:text-green-400",
  },
  CANCELLED: {
    label: "Cancelled",
    cls: "bg-red-100 text-red-700 dark:bg-red-500/15 dark:text-red-400",
  },
};

export const getEmployeeStatus = (status) =>
  EMPLOYEE_STATUS[status] ?? { label: status ?? "Unknown", cls: NEUTRAL };

export const getProjectStatus = (status) =>
  PROJECT_STATUS[status] ?? { label: status ?? "Unknown", cls: NEUTRAL };
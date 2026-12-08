export const LEVELS = [
  ["ELEMENTARY", "Elementary"], ["SECONDARY", "Secondary"], ["VOCATIONAL", "Vocational"],
  ["COLLEGE", "College"], ["GRADUATE", "Graduate"],
];

export const WORK_COLUMNS = [
  { key: "positionTitle", label: "Position / Job Title" },
  { key: "companyName", label: "Company Name" },
  { key: "startDate", label: "From", type: "date" },
  { key: "endDate", label: "To", type: "date" },
];

export const EDU_COLUMNS = [
  { key: "educationLevel", label: "Level", options: LEVELS },
  { key: "schoolName", label: "School Name" },
  { key: "course", label: "Strand / Course" },
  { key: "yearFrom", label: "From (year)", type: "number", placeholder: "YYYY" },
  { key: "yearTo", label: "To (year)", type: "number", placeholder: "YYYY" },
];
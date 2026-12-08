
export const EDIT_SECTIONS = [
  {
    value: "general",
    label: "General",
    title: "General",
    description: "Personal and contact information.",
  },
  {
    value: "employment",
    label: "Employment",
    title: "Employment",
    description: "Department, branch and hire details.",
  },
  {
    value: "ids",
    label: "Government IDs",
    title: "Government IDs",
    description: "Leave a field empty if the employee has no number on file.",
  },
];

export const sectionDomId = (value) => `employee-edit-${value}`;

export const TOOLBAR_HEIGHT = 56;
export const TABS_HEIGHT = 48;
export const SCROLL_OFFSET = TOOLBAR_HEIGHT + TABS_HEIGHT + 8; 
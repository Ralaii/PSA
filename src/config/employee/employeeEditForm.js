const CLEARABLE = new Set([
  "middleName", "phoneNum", "telephoneNum",
  "pagibigNum", "philhealthNum", "philsysNum", "tinNum",
]);

export const TAB_FIELDS = {
  general:    ["firstName", "lastName", "middleName", "birthDate", "gender", "civilStatus", "email", "phoneNum", "telephoneNum"],
  employment: ["department", "branchId", "hireDate"],
  ids:        ["pagibigNum", "philhealthNum", "philsysNum", "tinNum"],
};

export function buildPatch(values, dirty) {
  const body = {};
  for (const key of Object.keys(dirty)) {
    const v = typeof values[key] === "string" ? values[key].trim() : values[key];
    if (CLEARABLE.has(key)) body[key] = v ?? "";
    else if (v) body[key] = v;
  }
  return body;
}

export const tabHas = (map, tab, fields = TAB_FIELDS) => fields[tab].some((f) => map?.[f]);
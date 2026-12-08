const required = (label) => ({
  validate: (v) => (v && String(v).trim() ? true : `${label} is required`),
});
const digits = (re, message) => ({ pattern: { value: re, message } });

export const rules = {
  firstName: required("First name"),
  lastName: required("Last name"),
  department: required("Department"),
  email: {
    ...required("Email"),
    pattern: { value: /^\S+@\S+\.\S+$/, message: "Enter a valid email address" },
  },
  phoneNum: digits(/^09\d{9}$/, "Mobile must be 11 digits starting with 09"),
  pagibigNum: digits(/^\d{12}$/, "Pag-IBIG MID must be 12 digits"),
  philhealthNum: digits(/^\d{12}$/, "PhilHealth PIN must be 12 digits"),
  philsysNum: digits(/^\d{16}$/, "PhilSys number must be 16 digits"),
  tinNum: digits(/^\d{9}(\d{3}(\d{2})?)?$/, "TIN must be 9, 12 or 14 digits"),
  telephoneNum: { maxLength: { value: 30, message: "Too long" } },
  birthDate: {
    validate: (v) => !v || v < new Date().toISOString().slice(0, 10) || "Birth date must be in the past",
  },
};

export function toFormValues(e) {
  return {
    firstName: e.firstName ?? "",
    lastName: e.lastName ?? "",
    middleName: e.middleName ?? "",
    birthDate: e.birthDate ?? "",
    gender: e.gender ?? "",
    civilStatus: e.civilStatus ?? "",
    email: e.email ?? "",
    phoneNum: e.phoneNum ?? "",
    telephoneNum: e.telephoneNum ?? "",
    pagibigNum: e.pagibigNum ?? "",
    philhealthNum: e.philhealthNum ?? "",
    philsysNum: e.philsysNum ?? "",
    tinNum: e.tinNum ?? "",
    department: e.department ?? "",
    branchId: e.branchId ?? "",
    hireDate: e.hireDate ?? "",
  };
}
export const EMPTY_WORK = { positionTitle: "", companyName: "", startDate: "", endDate: "", present: false };
export const EMPTY_EDU = { educationLevel: "", schoolName: "", course: "", yearFrom: "", yearTo: "" };

const EMPTY = {
  personal: { firstName: "", middleName: "", lastName: "", nameExt: "" },
  info: { posting: null, previouslyEmployed: false, previousEmploymentDetails: "" },
  contact: {
    houseNum: "", street: "", subdivision: "", barangay: "",
    cityMunicipality: "", province: "", postalCode: "",
    email: "", contactNumber: "", altEmail: "", altContactNumber: "", onlineReferences: "",
  },
  coverLetter: "",
};

const stripNulls = (o) =>
  Object.fromEntries(Object.entries(o ?? {}).filter(([, v]) => v !== null && v !== undefined));

export function withDefaults(data) {
  return {
    personal: { ...EMPTY.personal, ...stripNulls(data?.personal) },
    info: { ...EMPTY.info, ...stripNulls(data?.info) },
    contact: { ...EMPTY.contact, ...stripNulls(data?.contact) },
    coverLetter: data?.coverLetter ?? "",
    workHistory: (data?.workHistory ?? []).map((r) => ({
      ...EMPTY_WORK, ...stripNulls(r), present: !r.endDate,
    })),
    education: (data?.education ?? []).map((r) => ({ ...EMPTY_EDU, ...stripNulls(r) })),
  };
}
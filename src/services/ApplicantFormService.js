import api from "./api";

const BASE = "/api/applicant";
const unwrap = (res) => res.data;

export const applicationFormService = {
  get: () => api.get(`${BASE}/application`).then(unwrap),

  getOpenPostings: () => api.get(`${BASE}/job-postings`).then(unwrap),

  savePersonal: (values) => api.put(`${BASE}/application/personal`, values).then(unwrap),

  saveInfo: ({ posting, ...rest }) =>
    api
      .put(`${BASE}/application/info`, { jobPostingId: posting?.id ?? null, ...rest })
      .then(unwrap),

  saveContact: (values) => api.put(`${BASE}/application/contact`, values).then(unwrap),

  saveCoverLetter: (text) =>
    api.put(`${BASE}/application/cover-letter`, { coverLetter: text }).then(unwrap),

  saveWorkHistory: (items) =>
    api.put(`${BASE}/application/work-history`, { items }).then(unwrap),

  saveEducation: (items) =>
    api.put(`${BASE}/application/education`, { items }).then(unwrap),

  submit: () => api.post(`${BASE}/application/submit`).then(unwrap),
};
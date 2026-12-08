import api from "./api";

export const jobPostingService = {
  getList: ({ page, size, sort, q, status, mine }) =>
    api
      .get("/api/hr/job-postings", {
        params: {
          page,
          size,
          sort,
          q: q || undefined,
          status: status || undefined,
          mine: mine || undefined,
        },
      })
      .then((r) => r.data),

  getById: (id) =>
    api.get(`/api/hr/job-postings/${id}`).then((r) => r.data),
  
  getApplicants: (id, { page, size, status }) =>
  api
    .get(`/api/hr/job-postings/${id}/applicants`, {
      params: {
        page,
        size,
        status: status || undefined,
      },
    })
    .then((r) => r.data),

  create: (body) =>
    api.post("/api/hr/postings", body).then((r) => r.data),

  update: (id, body) =>
    api.patch(`/api/hr/postings/${id}`, body).then((r) => r.data),

  updateStatus: (id, status) =>
    api.patch(`/api/hr/postings/${id}/status`, { status }).then((r) => r.data),
};
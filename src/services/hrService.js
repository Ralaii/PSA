import api from "./api";

export const previewCoe = async (employeeNumber, body) => {
  const res = await api.post(`/api/hr/preview-coe/${employeeNumber}/preview`, body, {
    responseType: "blob",
    timeout: 20000,
  });
  return res.data;
};
// COE request log: COEs someone actually asked for (walk-in or email)
export const coeRequestService = {
  // the log across all employees: { content, totalElements, ... }
  // deleted: only deleted entries; withPdf: only entries with a saved COE file (Files › COE)
  listAll: ({ page = 0, size = 25, q = "", deleted = false, withPdf = false } = {}) =>
    api
      .get("/api/hr/coe-requests", { params: { page, size, q, deleted: deleted || undefined, withPdf: withPdf || undefined } })
      .then((r) => r.data),
  list: (employeeNumber) =>
    api.get(`/api/hr/coe-requests/${encodeURIComponent(employeeNumber)}`).then((r) => r.data),
  log: (employeeNumber, body) =>
    api.post(`/api/hr/coe-requests/${encodeURIComponent(employeeNumber)}`, body).then((r) => r.data),
  // soft delete: it can be restored
  remove: (id) => api.delete(`/api/hr/coe-requests/${id}`).then((r) => r.data),
  restore: (id) => api.post(`/api/hr/coe-requests/${id}/restore`).then((r) => r.data),
  // the COE PDF saved when the request was logged, as a Blob
  pdf: (id) =>
    api.get(`/api/hr/coe-requests/${id}/pdf`, { responseType: "blob", timeout: 30_000 }).then((r) => r.data),
};

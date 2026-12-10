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
  listAll: ({ page = 0, size = 25, q = "" } = {}) =>
    api.get("/api/hr/coe-requests", { params: { page, size, q } }).then((r) => r.data),
  list: (employeeNumber) =>
    api.get(`/api/hr/coe-requests/${encodeURIComponent(employeeNumber)}`).then((r) => r.data),
  log: (employeeNumber, body) =>
    api.post(`/api/hr/coe-requests/${encodeURIComponent(employeeNumber)}`, body).then((r) => r.data),
  remove: (id) => api.delete(`/api/hr/coe-requests/${id}`).then((r) => r.data),
};

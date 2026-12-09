import api from "./api";
import { fileService } from "./fileService";

// Contracts: each person's contracts with their extensions, scans and surveys,
// plus the Contracts page (all contracts, by end date).
const base = (employeeId) => `/api/employees/${employeeId}/contracts`;

export const contractService = {
  forEmployee: (employeeId) => api.get(base(employeeId)).then((r) => r.data),

  list: ({ q, status, unsatisfactory, sort, page, size }) =>
    api
      .get("/api/contracts", {
        params: { q: q || undefined, status: status || undefined, unsatisfactory: unsatisfactory || undefined, sort, page, size },
      })
      .then((r) => r.data),

  create: (employeeId, body) => api.post(base(employeeId), body).then((r) => r.data),

  update: (employeeId, contractId, body) =>
    api.put(`${base(employeeId)}/${contractId}`, body).then((r) => r.data),

  addExtension: (employeeId, contractId, body) =>
    api.post(`${base(employeeId)}/${contractId}/extensions`, body).then((r) => r.data),

  updateExtension: (employeeId, extensionId, body) =>
    api.put(`${base(employeeId)}/extensions/${extensionId}`, body).then((r) => r.data),

  evaluate: (employeeId, contractId, body) =>
    api.put(`${base(employeeId)}/${contractId}/evaluation`, body).then((r) => r.data),

  evaluationHistory: (employeeId, contractId) =>
    api.get(`${base(employeeId)}/${contractId}/evaluation/history`).then((r) => r.data),

  uploadFile: (employeeId, contractId, file) => {
    const fd = new FormData();
    fd.append("file", file);
    return api
      .post(`${base(employeeId)}/${contractId}/file`, fd, {
        headers: { "Content-Type": "multipart/form-data" },
        timeout: 30_000,
      })
      .then((r) => r.data);
  },

  linkFile: (employeeId, contractId, documentId) =>
    api.put(`${base(employeeId)}/${contractId}/file`, { documentId }).then((r) => r.data),

  open: (documentId) => fileService.open(documentId),
};

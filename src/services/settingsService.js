import api from "./api";

export const settingsService = {
  getCoe: () => api.get("/api/settings/coe").then((r) => r.data),

  updateCoe: (body) => api.put("/api/settings/coe", body).then((r) => r.data),

  // Left logo of the COE footer (the right one is the fixed PSA QR logo).
  listFooterLogos: () => api.get("/api/settings/coe/footer-logos").then((r) => r.data),

  addFooterLogo: ({ name, file, makeDefault = false }) => {
    const fd = new FormData();
    fd.append("name", name);
    fd.append("makeDefault", String(makeDefault));
    fd.append("file", file);
    return api
      .post("/api/settings/coe/footer-logos", fd, {
        headers: { "Content-Type": "multipart/form-data" },
        timeout: 30_000,
      })
      .then((r) => r.data);
  },

  setDefaultFooterLogo: (id) => api.put(`/api/settings/coe/footer-logos/${id}/default`),

  deleteFooterLogo: (id) => api.delete(`/api/settings/coe/footer-logos/${id}`),

  // ADMIN only. Empty filters are left out.
  getAuditLogs: ({ page = 0, size = 25, ...filters } = {}) =>
    api
      .get("/api/admin/audit-logs", {
        params: {
          page,
          size,
          ...Object.fromEntries(Object.entries(filters).filter(([, v]) => v)),
        },
      })
      .then((r) => r.data),
};

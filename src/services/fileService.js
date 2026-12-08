import api from "./api";

const BASE = "/api/document/documents";

// Files page (HR/ADMIN): every stored file, not only the signed-in user's.
export const fileService = {
  list: ({ q = "", type = "", expiry = "", page = 0, size = 25 } = {}) =>
    api
      .get(BASE, { params: { q: q || undefined, type: type || undefined, expiry: expiry || undefined, page, size } })
      .then((r) => r.data),

  upload: ({ employeeId, type, expiresAt, file }) => {
    const fd = new FormData();
    fd.append("employeeId", employeeId);
    fd.append("type", type);
    if (expiresAt) fd.append("expiresAt", expiresAt);
    fd.append("file", file);
    return api
      .post(BASE, fd, { headers: { "Content-Type": "multipart/form-data" }, timeout: 30_000 })
      .then((r) => r.data);
  },

  // moves it to the Trash (ADMIN can restore it for 30 days)
  trash: (id) => api.delete(`${BASE}/${id}`),

  open: async (id) => {
    const res = await api.get(`${BASE}/${id}`, { responseType: "blob", timeout: 30_000 });
    const url = URL.createObjectURL(res.data);
    window.open(url, "_blank", "noopener");
    setTimeout(() => URL.revokeObjectURL(url), 60_000);
  },
};

import api from "./api";

const BASE = "/api/admin/trash/documents";

// ADMIN only.
export const trashService = {
  list: ({ q = "", page = 0, size = 25 } = {}) =>
    api.get(BASE, { params: { q: q || undefined, page, size } }).then((r) => r.data),

  restore: (ids) => api.post(`${BASE}/restore`, { ids }).then((r) => r.data),

  // deletes the files for good
  purge: (ids) => api.post(`${BASE}/purge`, { ids }).then((r) => r.data),

  empty: () => api.delete(BASE).then((r) => r.data),

  // opens a trashed PDF in a new tab so it can be checked first
  preview: async (id) => {
    const res = await api.get(`${BASE}/${id}/file`, { responseType: "blob", timeout: 30_000 });
    const url = URL.createObjectURL(res.data);
    window.open(url, "_blank", "noopener");
    setTimeout(() => URL.revokeObjectURL(url), 60_000);
  },
};

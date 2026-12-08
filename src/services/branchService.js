import api from "./api";

const ADMIN = "/api/admin/branches";

export const branchService = {
  // dropdowns: active branches only
  getActiveBranches: () =>
    api.get("/api/branch/active").then((r) => r.data),

  // Settings › Masterlist › Branches (Admin only), with usage counts
  getMasterlist: () => api.get(ADMIN).then((r) => r.data),

  create: ({ name, location }) => api.post(ADMIN, { name, location }).then((r) => r.data),

  update: (id, { name, location }) => api.put(`${ADMIN}/${id}`, { name, location }).then((r) => r.data),

  setActive: (id, active) => api.put(`${ADMIN}/${id}/active`, { active }).then((r) => r.data),

  remove: (id) => api.delete(`${ADMIN}/${id}`).then((r) => r.data),
};

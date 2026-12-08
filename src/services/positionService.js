import api from "./api";

export const positionService = {
  getAll: () => api.get("/api/positions").then((r) => r.data),

  // with usage counts, for Settings > Positions
  getMasterlist: () => api.get("/api/positions/masterlist").then((r) => r.data),

  // returns the existing position if the name is already taken
  create: (name) => api.post("/api/positions", { name }).then((r) => r.data),

  rename: (id, name) => api.put(`/api/positions/${id}`, { name }).then((r) => r.data),

  remove: (id) => api.delete(`/api/positions/${id}`).then((r) => r.data),
};

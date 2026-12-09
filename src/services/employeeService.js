import api from "./api";

export const employeeService = {
  getAll: ({ page = 0, size = 25, q = "", status } = {}) =>
    api
      .get("/api/employees", {
        params: { page, size, sort: "employeeNumber,asc", q: q || undefined, status: status || undefined },
      })
      .then((res) => res.data),

  // the signed-in user's own employee record
  getMine: () =>
    api.get("/api/employees/me").then((res) => res.data),

  getById: (id) =>
    api.get(`/api/employees/${id}`).then((res) => res.data),

  search: (q, limit = 5) =>
    api.get("/api/employees/search", { params: { q, limit } }).then((res) => res.data),

  create: (body) =>
    api.post("/api/employees", body).then((res) => res.data),

  update: (id, body) =>
    api.patch(`/api/employees/${id}`, body).then((res) => res.data),

  getForEdit: (id) =>
    api.get(`/api/employees/${id}/edit`).then((res) => res.data),
};
import api from "./api";

export const employeeService = {
  getAll: ({ page = 0, size = 25, q = "", status } = {}) =>
    api
      .get("/api/employees", {
        params: { page, size, sort: "employeeNumber,asc", q: q || undefined, status: status || undefined },
      })
      .then((res) => res.data),

  // current personnel ranked by recorded service, most first
  lengthOfService: ({ page = 0, size = 25, q = "", review = false } = {}) =>
    api
      .get("/api/employees/length-of-service", {
        params: { page, size, q: q || undefined, review: review || undefined },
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

  // next SR-<year>-<number> for a hire date (a suggestion; staff may type another)
  nextNumber: (hireDate) =>
    api.get("/api/employees/next-number", { params: { hireDate: hireDate || undefined } }).then((res) => res.data.number),

  changeNumber: (id, employeeNumber) =>
    api.put(`/api/employees/${id}/employee-number`, { employeeNumber }).then((res) => res.data.number),

  numberHistory: (id) =>
    api.get(`/api/employees/${id}/employee-number/history`).then((res) => res.data),

  getForEdit: (id) =>
    api.get(`/api/employees/${id}/edit`).then((res) => res.data),
};
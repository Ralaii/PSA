import api from "./api";

export const projectService = {
  getList: ({ page, size, sort, q, projectStatus }) =>
    api
      .get("/api/project", {
        params: {
          page,
          size,
          sort,
          q: q || undefined,
          projectStatus: projectStatus || undefined,
        },
      })
      .then((r) => r.data),

  getById: (id) =>
    api.get(`/api/project/${id}`)
      .then((r) => r.data),

  search: (q, limit) =>
    api.get("/api/project/search", { params: { q, limit } })
      .then((r) => r.data),

  create: (body) =>
    api.post("/api/project/new", body)
      .then((r) => r.data),

  addMember: (projectId, body) =>
    api.post(`/api/project/${projectId}/members`, body)
      .then((r) => r.data),

  updateMember: (projectId, assignmentId, body) =>
    api.patch(`/api/project/${projectId}/members/${assignmentId}`, body)
      .then((r) => r.data),

  updateProject: (id, body) =>
    api.patch(`/api/project/${id}`, body)
      .then((r) => r.data)
};
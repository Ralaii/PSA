import api from "./api";

export const branchService = {
  getActiveBranches: () =>
    api.get("/api/branch/active").then((r) => r.data),
}
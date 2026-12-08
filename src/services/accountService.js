import api from "./api";

const BASE = "/api/admin/accounts";

// ADMIN only: Settings > Accounts
export const accountService = {
  list: () => api.get(BASE).then((r) => r.data),

  changeRole: (id, role) => api.patch(`${BASE}/${id}/role`, { role }).then((r) => r.data),

  changeStatus: (id, status) => api.patch(`${BASE}/${id}/status`, { status }).then((r) => r.data),
};

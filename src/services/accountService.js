import api from "./api";

const BASE = "/api/admin/accounts";

// ADMIN only: Settings > Accounts
export const accountService = {
  list: () => api.get(BASE).then((r) => r.data),

  changeRole: (id, role) => api.patch(`${BASE}/${id}/role`, { role }).then((r) => r.data),

  changeStatus: (id, status) => api.patch(`${BASE}/${id}/status`, { status }).then((r) => r.data),

  // Super Admin only: hand the Super Admin role to an active Admin
  transferSuperAdmin: (id) => api.post(`${BASE}/${id}/transfer-superadmin`).then((r) => r.data),

  // deletes a sign-up that is still awaiting approval
  reject: (id) => api.delete(`${BASE}/${id}`).then(() => undefined),
};

const INVITES = "/api/admin/invitations";

// ADMIN only: Settings > Accounts > Invite
export const invitationService = {
  listOpen: () => api.get(INVITES).then((r) => r.data),

  // { id, email, role, expiresAt, link, emailed }: the only time the link is returned
  create: ({ email, role }) => api.post(INVITES, { email, role }).then((r) => r.data),

  revoke: (id) => api.delete(`${INVITES}/${id}`).then(() => undefined),
};

import api from "./api";

export const loginRequest = async ({ identifier, password }) => {
  const { data } = await api.post("/api/auth/login", {
    username: identifier, 
    password,
  });
  return data;
};

export const registerRequest = async (fields) => {
  const { data } = await api.post("/api/auth/register", fields);
  return data;
};

// invite link page (public)
export const getInvitationRequest = async (token) => {
  const { data } = await api.get(`/api/auth/invitations/${encodeURIComponent(token)}`);
  return data;
};

export const acceptInvitationRequest = async (token, fields) => {
  const { data } = await api.post(`/api/auth/invitations/${encodeURIComponent(token)}/accept`, fields);
  return data;
};

// forgot password (public)
export const forgotPasswordRequest = async (email) => {
  const { data } = await api.post("/api/auth/password/forgot", { email });
  return data; // { mailConfigured }
};

export const getPasswordResetRequest = async (token) => {
  const { data } = await api.get(`/api/auth/password/reset/${encodeURIComponent(token)}`);
  return data; // { username, expiresAt }
};

export const resetPasswordRequest = async (token, password) => {
  await api.post(`/api/auth/password/reset/${encodeURIComponent(token)}`, { password });
};

// email confirmation
export const verifyEmailRequest = async (token) => {
  const { data } = await api.post(`/api/auth/email/verify/${encodeURIComponent(token)}`);
  return data; // { username, email }
};

export const resendVerificationRequest = async (email) => {
  const { data } = await api.post("/api/auth/email/resend", { email });
  return data; // { mailConfigured }
};

export const getEmailStatusRequest = async () => {
  const { data } = await api.get("/api/auth/email/status");
  return data; // { email, verified }
};

export const changeEmailRequest = async ({ email, currentPassword }) => {
  const { data } = await api.put("/api/auth/email", { email, currentPassword });
  return data; // { email, verified }
};

// my own sign-in details
export const changePasswordRequest = async ({ currentPassword, newPassword }) => {
  await api.put("/api/auth/password", { currentPassword, newPassword });
};

export const changeUsernameRequest = async ({ username, currentPassword }) => {
  const { data } = await api.put("/api/auth/username", { username, currentPassword });
  return data; // the refreshed "me"
};

export const sendVerificationRequest = async () => {
  const { data } = await api.post("/api/auth/email/send");
  return data; // { mailConfigured }
};

export const getMeRequest = async () => {
  try {
    const { data } = await api.get("/api/auth/me");
    return data;
  } catch (err) {
    if (err.status === 401) return null;
    throw err;
  }
}

export const logoutRequest = async () => await api.post("api/auth/logout")
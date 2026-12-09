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
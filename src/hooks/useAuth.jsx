import { useLocation, useNavigate } from "react-router";
import { loginRequest, logoutRequest, registerRequest } from "../services/authService";
import { useQueryClient } from "@tanstack/react-query";
import { homeFor } from "../config/constant/role";
import { useToastMutation } from "./useToastMutation";

function useAuth() {
  const navigate = useNavigate();
  const queryClient = useQueryClient();
  const state = useLocation().state;
  const from = state?.from ? state.from.pathname + state.from.search : null;

  // LOGIN
  const loginMutation = useToastMutation({
    mutationFn: loginRequest,
    messages: {
      loading: "Logging in...",
      success: (data) => `Welcome back, ${data.name}!`,
      error: "Login failed.",
    },
    onSuccess: (data) => {
      queryClient.setQueryData(["me"], data);
      navigate(from ?? homeFor(data.role), { replace: true });
    },
  });

    // REGISTER
  const registerMutation = useToastMutation({
    mutationFn: registerRequest,
    messages: {
      loading: "Creating account...",
      success: "Account created. If you gave an email, open the confirmation link we sent. An admin needs to approve the account before you can sign in.",
      error: "Registration failed.",
    },
    onSuccess: () => navigate("/login"),
  });

  // confirmPassword is only checked on the form; the API doesn't take it
  const register = (fields) => {
    const body = { ...fields };
    delete body.confirmPassword;
    registerMutation.mutate(body);
  }

  // LOGOUT
  const logoutMutation = useToastMutation({
    mutationFn: logoutRequest,
    messages: {
      loading: "Logging out...",
      success: "Logged out successfully.",
      error: "Failed to logout.",
    },
    onSuccess: () => {
      queryClient.clear();
      navigate("/login", { replace: true });
    },
  });



  return {
    login: loginMutation.mutate,
    logout: logoutMutation.mutate,
    register,

    isLoggingIn: loginMutation.isPending,
    isLoggingOut: logoutMutation.isPending,
    isRegistering: registerMutation.isPending,
  };
}

export default useAuth;
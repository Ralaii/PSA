import { useQuery } from "@tanstack/react-query";
import { accountService, invitationService } from "@/services/accountService";
import { useToastMutation } from "@/hooks/useToastMutation";
import { settingsKeys } from "@/hooks/useAppSettings";

export const accountKeys = {
  all: ["accounts"],
  invites: ["accounts", "invites"],
};

export function useAccounts() {
  return useQuery({
    queryKey: accountKeys.all,
    queryFn: accountService.list,
  });
}

export const useChangeAccountRole = () =>
  useToastMutation({
    mutationFn: ({ id, role }) => accountService.changeRole(id, role),
    invalidateKeys: [accountKeys.all, settingsKeys.auditAll],
    messages: {
      loading: "Changing role…",
      success: "Role changed",
      error: "Failed to change role",
    },
  });

export const useChangeAccountStatus = () =>
  useToastMutation({
    mutationFn: ({ id, status }) => accountService.changeStatus(id, status),
    invalidateKeys: [accountKeys.all, settingsKeys.auditAll],
    messages: {
      loading: "Updating access…",
      success: "Access updated",
      error: "Failed to update access",
    },
  });

export const useRejectAccount = () =>
  useToastMutation({
    mutationFn: (id) => accountService.reject(id),
    invalidateKeys: [accountKeys.all, settingsKeys.auditAll],
    messages: {
      loading: "Rejecting sign-up…",
      success: "Sign-up rejected",
      error: "Failed to reject sign-up",
    },
  });

export function useOpenInvitations() {
  return useQuery({
    queryKey: accountKeys.invites,
    queryFn: invitationService.listOpen,
  });
}

export const useCreateInvitation = () =>
  useToastMutation({
    mutationFn: (fields) => invitationService.create(fields),
    invalidateKeys: [accountKeys.invites, settingsKeys.auditAll],
    messages: {
      loading: "Creating invitation…",
      success: (res) => (res.emailed ? "Invitation emailed" : "Invitation created"),
      error: "Failed to create invitation",
    },
  });

export const useRevokeInvitation = () =>
  useToastMutation({
    mutationFn: (id) => invitationService.revoke(id),
    invalidateKeys: [accountKeys.invites, settingsKeys.auditAll],
    messages: {
      loading: "Revoking invitation…",
      success: "Invitation revoked",
      error: "Failed to revoke invitation",
    },
  });

export const useTransferSuperAdmin = () =>
  useToastMutation({
    mutationFn: (id) => accountService.transferSuperAdmin(id),
    // your own role changes too
    invalidateKeys: [accountKeys.all, settingsKeys.auditAll, ["me"]],
    messages: {
      loading: "Handing over the Super Admin role…",
      success: "Super Admin role handed over",
      error: "Failed to hand over the Super Admin role",
    },
  });

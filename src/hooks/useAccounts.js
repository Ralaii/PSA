import { useQuery } from "@tanstack/react-query";
import { accountService } from "@/services/accountService";
import { useToastMutation } from "@/hooks/useToastMutation";
import { settingsKeys } from "@/hooks/useAppSettings";

export const accountKeys = {
  all: ["accounts"],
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

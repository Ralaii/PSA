import { useQuery } from "@tanstack/react-query";
import { backupService } from "@/services/backupService";
import { useToastMutation } from "@/hooks/useToastMutation";
import { settingsKeys } from "@/hooks/useAppSettings";

export const backupKeys = {
  info: ["backup", "info"],
};

export function useBackupInfo() {
  return useQuery({
    queryKey: backupKeys.info,
    queryFn: backupService.info,
  });
}

export const useDownloadBackup = () =>
  useToastMutation({
    mutationFn: backupService.download,
    invalidateKeys: [backupKeys.info, settingsKeys.auditAll],
    messages: {
      loading: "Preparing backup… this can take a minute",
      success: "Backup downloaded",
      error: "Failed to create the backup",
    },
  });

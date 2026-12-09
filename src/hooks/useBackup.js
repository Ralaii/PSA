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
    mutationFn: (options) => backupService.download(options),
    invalidateKeys: [backupKeys.info, settingsKeys.auditAll],
    messages: {
      loading: "Preparing backup… this can take a minute",
      success: "Backup downloaded",
      error: "Failed to create the backup",
    },
  });

export const useRestoreBackup = () =>
  useToastMutation({
    mutationFn: ({ file, onProgress }) => backupService.restore(file, onProgress),
    messages: {
      loading: "Restoring… don't close this tab",
      success: "Backup restored. Everyone has been signed out.",
      error: "The restore failed. Nothing was changed.",
    },
  });

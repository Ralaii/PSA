import { keepPreviousData, useQuery } from "@tanstack/react-query";
import { trashService } from "@/services/trashService";
import { useToastMutation } from "@/hooks/useToastMutation";
import { settingsKeys } from "@/hooks/useAppSettings";

export const trashKeys = {
  all: ["trash"],
  documents: (params) => ["trash", "documents", params],
};

// Days a file stays in the Trash; matches TrashService.RETENTION on the backend.
export const TRASH_RETENTION_DAYS = 30;

const files = (n) => `${n} ${n === 1 ? "file" : "files"}`;

export const useTrashedDocuments = (params) =>
  useQuery({
    queryKey: trashKeys.documents(params),
    queryFn: () => trashService.list(params),
    placeholderData: keepPreviousData,
  });

// ["files"] is fileKeys.all (hooks/useFiles); written out to avoid a circular import
const FILES_KEY = ["files"];

export const useRestoreDocuments = () =>
  useToastMutation({
    mutationFn: (ids) => trashService.restore(ids),
    invalidateKeys: [trashKeys.all, FILES_KEY, settingsKeys.auditAll],
    messages: {
      loading: "Restoring…",
      success: "Restored",
      error: "Failed to restore",
    },
  });

export const usePurgeDocuments = () =>
  useToastMutation({
    mutationFn: (ids) => trashService.purge(ids),
    invalidateKeys: [trashKeys.all, settingsKeys.auditAll],
    messages: {
      loading: "Deleting for good…",
      success: "Deleted for good",
      error: "Failed to delete",
    },
  });

export const useEmptyTrash = () =>
  useToastMutation({
    mutationFn: () => trashService.empty(),
    invalidateKeys: [trashKeys.all, settingsKeys.auditAll],
    messages: {
      loading: "Emptying the Trash…",
      success: "Trash emptied",
      error: "Failed to empty the Trash",
    },
  });

export { files as fileCount };

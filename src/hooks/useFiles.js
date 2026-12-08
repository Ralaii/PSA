import { keepPreviousData, useQuery } from "@tanstack/react-query";
import { fileService } from "@/services/fileService";
import { useToastMutation } from "@/hooks/useToastMutation";
import { trashKeys } from "@/hooks/useTrash";
import { settingsKeys } from "@/hooks/useAppSettings";

export const fileKeys = {
  all: ["files"],
  list: (params) => ["files", "list", params],
};

export const useFiles = (params) =>
  useQuery({
    queryKey: fileKeys.list(params),
    queryFn: () => fileService.list(params),
    placeholderData: keepPreviousData,
  });

export const useUploadFile = () =>
  useToastMutation({
    mutationFn: (body) => fileService.upload(body),
    invalidateKeys: [fileKeys.all, settingsKeys.auditAll],
    messages: {
      loading: "Uploading…",
      success: "File uploaded",
      error: "Upload failed",
    },
  });

export const useTrashFile = () =>
  useToastMutation({
    mutationFn: (id) => fileService.trash(id),
    invalidateKeys: [fileKeys.all, trashKeys.all, settingsKeys.auditAll],
    messages: {
      loading: "Moving to Trash…",
      success: "Moved to Trash",
      error: "Couldn't move the file to Trash",
    },
  });

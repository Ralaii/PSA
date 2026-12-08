import { useQuery } from "@tanstack/react-query";
import { contractService } from "@/services/contractService";
import { useToastMutation } from "@/hooks/useToastMutation";
import { fileKeys } from "@/hooks/useFiles";
import { settingsKeys } from "@/hooks/useAppSettings";

export const contractKeys = {
  all: ["contracts"],
  forEmployee: (employeeId) => ["contracts", employeeId],
};

export function useContracts(employeeId, { enabled = true } = {}) {
  return useQuery({
    queryKey: contractKeys.forEmployee(employeeId),
    queryFn: () => contractService.list(employeeId),
    enabled: !!employeeId && enabled,
  });
}

export const useUploadContract = (employeeId) =>
  useToastMutation({
    mutationFn: (file) => contractService.upload({ employeeId, file }),
    invalidateKeys: [contractKeys.forEmployee(employeeId), fileKeys.all, settingsKeys.auditAll],
    messages: {
      loading: "Uploading contract…",
      success: "Contract uploaded",
      error: "Upload failed",
    },
  });

import { keepPreviousData, useQuery } from "@tanstack/react-query";
import { contractService } from "@/services/contractService";
import { useToastMutation } from "@/hooks/useToastMutation";
import { fileKeys } from "@/hooks/useFiles";
import { employeeKeys } from "@/hooks/useEmployees";
import { settingsKeys } from "@/hooks/useAppSettings";
import { projectKeys } from "@/hooks/useProject";

export const contractKeys = {
  all: ["contracts"],
  forEmployee: (employeeId) => ["contracts", "employee", employeeId],
  list: (params) => ["contracts", "list", params],
  evaluationHistory: (contractId) => ["contracts", "evaluation-history", contractId],
};

export function useContracts(employeeId, { enabled = true } = {}) {
  return useQuery({
    queryKey: contractKeys.forEmployee(employeeId),
    queryFn: () => contractService.forEmployee(employeeId),
    enabled: !!employeeId && enabled,
  });
}

export function useContractList(params) {
  return useQuery({
    queryKey: contractKeys.list(params),
    queryFn: () => contractService.list(params),
    placeholderData: keepPreviousData,
  });
}

// a contract change can move the employee's current period, position and category,
// and the status of its file on Files › Contracts (which goes by the contract's end date)
const changed = [contractKeys.all, employeeKeys.all, fileKeys.all, settingsKeys.auditAll];

export const useSaveContract = (employeeId) =>
  useToastMutation({
    mutationFn: ({ id, body }) =>
      id ? contractService.update(employeeId, id, body) : contractService.create(employeeId, body),
    // the person is added to the contract's surveys, so project pages change too
    invalidateKeys: [...changed, projectKeys.all],
    messages: { loading: "Saving contract…", success: "Contract saved", error: "Couldn't save the contract" },
  });

export const useSaveExtension = (employeeId) =>
  useToastMutation({
    mutationFn: ({ contractId, extensionId, body }) =>
      extensionId
        ? contractService.updateExtension(employeeId, extensionId, body)
        : contractService.addExtension(employeeId, contractId, body),
    invalidateKeys: changed,
    messages: { loading: "Saving extension…", success: "Extension saved", error: "Couldn't save the extension" },
  });

/** Every saved state of a contract's remarks and Unsatisfactory tag, newest first. */
export function useEvaluationHistory(employeeId, contractId, { enabled = true } = {}) {
  return useQuery({
    queryKey: contractKeys.evaluationHistory(contractId),
    queryFn: () => contractService.evaluationHistory(employeeId, contractId),
    enabled: !!employeeId && !!contractId && enabled,
  });
}

export const useSaveEvaluation = (employeeId) =>
  useToastMutation({
    mutationFn: ({ contractId, body }) => contractService.evaluate(employeeId, contractId, body),
    invalidateKeys: [contractKeys.all, settingsKeys.auditAll],
    messages: { loading: "Saving remarks…", success: "Remarks saved", error: "Couldn't save the remarks" },
  });

export const useContractFile = (employeeId) =>
  useToastMutation({
    mutationFn: ({ contractId, file, documentId }) =>
      file
        ? contractService.uploadFile(employeeId, contractId, file)
        : contractService.linkFile(employeeId, contractId, documentId),
    invalidateKeys: [contractKeys.all, fileKeys.all, settingsKeys.auditAll],
    messages: { loading: "Saving file…", success: "Contract file saved", error: "Couldn't save the file" },
  });

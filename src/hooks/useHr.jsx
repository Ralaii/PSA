import { useEffect, useRef, useState } from "react";
import { keepPreviousData, useMutation, useQuery } from "@tanstack/react-query";
import { coeRequestService, previewCoe } from "@/services/hrService";
import { useToastMutation } from "@/hooks/useToastMutation";
import { dashboardKeys } from "@/hooks/useDashboard";
import { settingsKeys } from "@/hooks/useAppSettings";

export function useCoePreview(employeeNumber) {
  const [url, setUrl] = useState(null);
  const urlRef = useRef(null);

  const { mutate, isPending, error } = useMutation({
    mutationFn: (body) => previewCoe(employeeNumber, body),
    onSuccess: (blob) => {
      if (urlRef.current) URL.revokeObjectURL(urlRef.current);
      urlRef.current = URL.createObjectURL(blob);
      setUrl(urlRef.current);
    },
  });

  useEffect(
    () => () => {
      if (urlRef.current) URL.revokeObjectURL(urlRef.current);
    },
    []
  );

  return { url, isPending, error, generate: mutate };
}

export const coeRequestKeys = {
  all: ["coe-requests"],
  forEmployee: (employeeNumber) => ["coe-requests", employeeNumber],
  allList: (params) => ["coe-requests", "all", params],
};

/**
 * The COE request log across all employees, newest first (Employee page tab, Files › COE).
 * deleted: only deleted entries; withPdf: only entries with a saved COE file.
 */
export function useAllCoeRequests({ page = 0, size = 25, q = "", deleted = false, withPdf = false, enabled = true } = {}) {
  return useQuery({
    queryKey: coeRequestKeys.allList({ page, size, q, deleted, withPdf }),
    queryFn: () => coeRequestService.listAll({ page, size, q, deleted, withPdf }),
    placeholderData: keepPreviousData,
    enabled,
  });
}

/** COEs this person asked for (walk-in or email), newest first. */
export function useCoeRequests(employeeNumber) {
  return useQuery({
    queryKey: coeRequestKeys.forEmployee(employeeNumber),
    queryFn: () => coeRequestService.list(employeeNumber),
    enabled: !!employeeNumber,
  });
}

const coeRequestChanged = [coeRequestKeys.all, dashboardKeys.all, settingsKeys.auditAll];

export const useLogCoeRequest = (employeeNumber) =>
  useToastMutation({
    mutationFn: (body) => coeRequestService.log(employeeNumber, body),
    invalidateKeys: coeRequestChanged,
    messages: { loading: "Logging request…", success: "COE request logged", error: "Couldn't log the request" },
  });

export const useDeleteCoeRequest = () =>
  useToastMutation({
    mutationFn: (id) => coeRequestService.remove(id),
    invalidateKeys: coeRequestChanged,
    messages: { loading: "Deleting…", success: "Log entry deleted", error: "Couldn't delete the entry" },
  });

export const useRestoreCoeRequest = () =>
  useToastMutation({
    mutationFn: (id) => coeRequestService.restore(id),
    invalidateKeys: coeRequestChanged,
    messages: { loading: "Restoring…", success: "Log entry restored", error: "Couldn't restore the entry" },
  });

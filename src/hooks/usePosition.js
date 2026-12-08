import { useQuery } from "@tanstack/react-query";
import { positionService } from "@/services/positionService";
import { useToastMutation } from "@/hooks/useToastMutation";
import { employeeKeys } from "@/hooks/useEmployees";

// ["positions"] is the prefix of both, so invalidating `all` refreshes the masterlist too.
export const positionKeys = {
  all: ["positions"],
  masterlist: ["positions", "masterlist"],
};

export function usePositions() {
  return useQuery({
    queryKey: positionKeys.all,
    queryFn: positionService.getAll,
    staleTime: 5 * 60 * 1000,
  });
}

export function usePositionMasterlist() {
  return useQuery({
    queryKey: positionKeys.masterlist,
    queryFn: positionService.getMasterlist,
  });
}

export const useCreatePosition = () =>
  useToastMutation({
    mutationFn: (name) => positionService.create(name),
    invalidateKeys: [positionKeys.all],
    messages: {
      loading: "Adding position…",
      success: "Position added",
      error: "Failed to add position",
    },
  });

export const useRenamePosition = () =>
  useToastMutation({
    mutationFn: ({ id, name }) => positionService.rename(id, name),
    // employee pages show the position name
    invalidateKeys: [positionKeys.all, employeeKeys.all],
    messages: {
      loading: "Renaming position…",
      success: "Position renamed",
      error: "Failed to rename position",
    },
  });

export const useDeletePosition = () =>
  useToastMutation({
    mutationFn: (id) => positionService.remove(id),
    invalidateKeys: [positionKeys.all],
    messages: {
      loading: "Deleting position…",
      success: "Position deleted",
      error: "Failed to delete position",
    },
  });

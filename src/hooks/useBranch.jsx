import { branchService } from "@/services/branchService"
import { useQuery } from "@tanstack/react-query"
import { useMemo } from "react";
import { useToastMutation } from "@/hooks/useToastMutation";
import { employeeKeys } from "@/hooks/useEmployees";

// ["branches"] is the prefix of both, so invalidating `all` refreshes the masterlist too.
export const branchKeys = {
  all: ["branches"],
  masterlist: ["branches", "masterlist"],
}

export function useBranches() {
  return useQuery({
    queryKey: branchKeys.all,
    queryFn: branchService.getActiveBranches,
    staleTime: 5 * 60 * 1000
  })
}

export function useBranchOptions() {
  const { data, isPending } = useBranches();

  const items = useMemo(
    () =>
      (data ?? []).map((b) => ({
        id: b.id,
        title: b.name,
        sub: "",
        search: b.name,
      })),
    [data]
  );

  return { items, isPending };
}

// ---- Settings › Masterlist › Branches (Admin only) ----

export function useBranchMasterlist() {
  return useQuery({
    queryKey: branchKeys.masterlist,
    queryFn: branchService.getMasterlist,
  });
}

export const useCreateBranch = () =>
  useToastMutation({
    mutationFn: (body) => branchService.create(body),
    invalidateKeys: [branchKeys.all],
    messages: { loading: "Adding branch…", success: "Branch added", error: "Failed to add branch" },
  });

export const useUpdateBranch = () =>
  useToastMutation({
    mutationFn: ({ id, ...body }) => branchService.update(id, body),
    // employee pages show the branch name
    invalidateKeys: [branchKeys.all, employeeKeys.all],
    messages: { loading: "Saving branch…", success: "Branch saved", error: "Failed to save branch" },
  });

export const useSetBranchActive = () =>
  useToastMutation({
    mutationFn: ({ id, active }) => branchService.setActive(id, active),
    invalidateKeys: [branchKeys.all],
    messages: { loading: "Updating branch…", success: "Branch updated", error: "Failed to update branch" },
  });

export const useDeleteBranch = () =>
  useToastMutation({
    mutationFn: (id) => branchService.remove(id),
    invalidateKeys: [branchKeys.all],
    messages: { loading: "Deleting branch…", success: "Branch deleted", error: "Failed to delete branch" },
  });

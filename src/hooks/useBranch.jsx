import { branchService } from "@/services/branchService"
import { useQuery } from "@tanstack/react-query"
import { useMemo } from "react";

export const branchKeys = {
  all: ["branches"],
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
import { getMeRequest } from "@/services/authService";
import { useQuery } from "@tanstack/react-query";

const MAX_RETRIES = 3;

export function useMe(options = {}) {
  return useQuery({
    queryKey: ["me"],
    queryFn: getMeRequest,
    staleTime: 60 * 1000,
    refetchOnWindowFocus: false,
    retry: (count, err) =>
      count < MAX_RETRIES && (err.isNetworkError || err.status >= 500),
    retryDelay: (attempt) => Math.min(500 * 2 ** attempt, 2000),
    networkMode: "always",
    ...options,
  });
}
import { useQuery, keepPreviousData } from "@tanstack/react-query";
import { useToastMutation } from "@/hooks/useToastMutation";
import { jobPostingService } from "@/services/jobPostingService";

export const jobPostingKeys = {
  all: ["job-postings"],
  list: (params) => ["job-postings", "list", params],
  detail: (id) => ["job-postings", "detail", id],
  applicants: (id, params) => ["job-postings", "detail", id, "applicants", params],
};

export function useJobPostings({ page = 0, size = 25, sort, q = "", status, mine = false } = {}) {
  return useQuery({
    queryKey: jobPostingKeys.list({ page, size, sort, q, status, mine }),
    queryFn: () => jobPostingService.getList({ page, size, sort, q, status, mine }),
    placeholderData: keepPreviousData,
  });
}

export function useJobPosting(id) {
  return useQuery({ 
    queryKey: jobPostingKeys.detail(id),
    queryFn: () => jobPostingService.getById(id),
    enabled: !!id,
  });
}

export function useJobPostingApplicants(
  id,
  { page = 0, size = 25, status, enabled = true } = {}
) {
  return useQuery({
    queryKey: jobPostingKeys.applicants(id, { page, size, status }),
    queryFn: () => jobPostingService.getApplicants(id, { page, size, status }),
    enabled: !!id && enabled,
    placeholderData: keepPreviousData,
    staleTime: 1000 * 60 * 5,
  });
}

const useJobPostingMutation = (mutationFn, messages) =>
  useToastMutation({
    mutationFn,
    messages,
    invalidateKeys: [jobPostingKeys.all],
  });

export const useCreateJobPosting = () =>
  useJobPostingMutation((body) => jobPostingService.create(body), {
    loading: "Adding job posting…",
    success: "Successfully added job posting",
    error: "Failed to add job posting",
  });

export const useUpdateJobPosting = (id) =>
  useJobPostingMutation((body) => jobPostingService.update(id, body), {
    loading: "Saving job posting…",
    success: "Successfully updated job posting",
    error: "Failed to update job posting",
  });

export const useChangeJobPostingStatus = (id) =>
  useJobPostingMutation((status) => jobPostingService.updateStatus(id, status), {
    loading: "Updating status…",
    success: "Successfully updated status",
    error: "Failed to update status",
  });
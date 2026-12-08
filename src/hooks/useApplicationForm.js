import { applicationFormService } from "@/services/ApplicantFormService";
import { documentService } from "@/services/documentService";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";

export const applicationKeys = {
  form: ["applicant", "application"],
  postings: ["applicant", "job-postings"],
  documents: ["applicant", "documents"],
};

export const getErrorMessage = (err) =>
  err?.message || "Something went wrong. Please try again.";

export function useApplication() {
  return useQuery({
    queryKey: applicationKeys.form,
    queryFn: applicationFormService.get,
    staleTime: Infinity,
    refetchOnWindowFocus: false,
    retry: (count, err) => (err.status ?? 0) >= 500 && count < 2,
  });
}

export function useOpenPostings() {
  const { data, isPending } = useQuery({
    queryKey: applicationKeys.postings,
    queryFn: applicationFormService.getOpenPostings,
    staleTime: 60_000,
  });
  return { items: data ?? [], isPending };
}

export const jobPostingPicker = {
  placeholder: "Search positions...",
  local: true,
  useSearch: useOpenPostings,
};

export function useSubmitApplication() {
  const qc = useQueryClient();
  return useMutation({
    mutationFn: applicationFormService.submit,
    onSuccess: () => qc.invalidateQueries({ queryKey: applicationKeys.form }),
  });
}

export function useDocuments() {
  return useQuery({
    queryKey: applicationKeys.documents,
    queryFn: documentService.list,
  });
}

export function useUploadDocument() {
  const qc = useQueryClient();
  return useMutation({
    mutationFn: documentService.upload,
    onSuccess: () => qc.invalidateQueries({ queryKey: applicationKeys.documents }),
  });
}

export function useDeleteDocument() {
  const qc = useQueryClient();
  return useMutation({
    mutationFn: documentService.remove,
    onSuccess: () => qc.invalidateQueries({ queryKey: applicationKeys.documents }),
  });
}
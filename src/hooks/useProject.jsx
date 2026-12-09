import { useQuery, useMutation, useQueryClient, keepPreviousData } from "@tanstack/react-query";
import { projectService } from "@/services/projectService";
import { useToastMutation } from "@/hooks/useToastMutation";
import { employeeKeys } from "@/hooks/useEmployees";
import { settingsKeys } from "@/hooks/useAppSettings";

export const projectKeys = {
  all: ["projects"],
  list: (params) => ["projects", "list", params],
  detail: (id) => ["projects", "detail", id],
  contactList: (id, includeFormer) => ["projects", "contact-list", id, includeFormer],
};

/** Records a contact list download or printout in the audit log (no toast: the export itself is the feedback). */
export function useLogContactListExport(id) {
  const qc = useQueryClient();
  return useMutation({
    mutationFn: (body) => projectService.logContactListExport(id, body),
    onSuccess: () => qc.invalidateQueries({ queryKey: settingsKeys.auditAll }),
  });
}

/** A survey's members and how to reach them, for printing or Excel. */
export function useSurveyContactList(id, includeFormer, { enabled = true } = {}) {
  return useQuery({
    queryKey: projectKeys.contactList(id, includeFormer),
    queryFn: () => projectService.contactList(id, includeFormer),
    enabled: !!id && enabled,
    placeholderData: keepPreviousData,
  });
}

export function useProjects({ page = 0, size = 25, sort, q = "", projectStatus } = {}) {
  return useQuery({
    queryKey: projectKeys.list({ page, size, sort, q, projectStatus }),
    queryFn: () => projectService.getList({ page, size, sort, q, projectStatus }),
    placeholderData: keepPreviousData,
  });
}

export function useProject(id) {
  return useQuery({
    queryKey: projectKeys.detail(id),
    queryFn: () => projectService.getById(id),
    enabled: !!id,
  });
}

const useProjectMutation = (mutationFn, messages, extraKeys = []) =>
  useToastMutation({
    mutationFn,
    messages,
    invalidateKeys: [projectKeys.all, ...extraKeys],
  });

export const useCreateProject = () =>
  useProjectMutation((body) => projectService.create(body), {
    loading: "Adding project…",
    success: "Successfully added project",
    error: "Failed to add project",
  });

export const useUpdateProject = (projectId) =>
  useProjectMutation((body) => projectService.updateProject(projectId, body), {
    loading: "Saving project…",
    success: "Successfully updated project",
    error: "Failed to update project",
  });

const useMemberMutation = (mutationFn, messages) =>
  useProjectMutation(mutationFn, messages, [employeeKeys.all]);

export const useAddProjectMember = (projectId) =>
  useMemberMutation((body) => projectService.addMember(projectId, body), {
    loading: "Adding employee…",
    success: "Successfully added Employee to Project",
    error: "Failed to add Employee to Project",
  });

const patchMember = (projectId) => ({ assignmentId, ...body }) =>
  projectService.updateMember(projectId, assignmentId, body);

export const useUpdateProjectMember = (projectId) =>
  useMemberMutation(patchMember(projectId), {
    loading: "Updating member…",
    success: "Successfully updated Project Member",
    error: "Failed to update Project Member",
  });

export const useEndProjectMember = (projectId) =>
  useMemberMutation(patchMember(projectId), {
    loading: "Removing member…",
    success: "Successfully removed Employee from Project",
    error: "Failed to remove Employee from Project",
  });
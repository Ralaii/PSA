import { useQuery, keepPreviousData } from "@tanstack/react-query";
import { projectService } from "@/services/projectService";
import { useToastMutation } from "@/hooks/useToastMutation";
import { employeeKeys } from "@/hooks/useEmployees";

export const projectKeys = {
  all: ["projects"],
  list: (params) => ["projects", "list", params],
  detail: (id) => ["projects", "detail", id],
};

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
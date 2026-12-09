import { keepPreviousData, useQuery } from "@tanstack/react-query";
import { employeeService } from "../services/employeeService";
import { useToastMutation } from "@/hooks/useToastMutation";

export const employeeKeys = {
  all: ["employees"],
  list: (params) => ["employees", "list", params],
  detail: (id) => ["employees", "detail", id],
  mine: ["employees", "mine"],
  edit: (id) => ["employees", "edit", id],
};

export const useEmployees = ({ page = 0, size = 25, q = "", status } = {}) =>
  useQuery({
    queryKey: employeeKeys.list({ page, size, q, status }),
    queryFn: () => employeeService.getAll({ page, size, q, status }),
    placeholderData: keepPreviousData,
  });

export const useEmployee = (id) =>
  useQuery({
    queryKey: employeeKeys.detail(id),
    queryFn: () => employeeService.getById(id),
    enabled: !!id,
    retry: false,
  });

export const useMyEmployee = () =>
  useQuery({
    queryKey: employeeKeys.mine,
    queryFn: () => employeeService.getMine(),
    retry: false,
  });

export const useCreateEmployee = () =>
  useToastMutation({
    mutationFn: (body) => employeeService.create(body),
    invalidateKeys: [employeeKeys.all],
    messages: {
      loading: "Adding employee…",
      success: "Successfully added employee",
      error: "Failed to add employee",
    },
  });

export const useEmployeeForEdit = (id) =>
  useQuery({
    queryKey: employeeKeys.edit(id),
    queryFn: () => employeeService.getForEdit(id),
    enabled: !!id,
    retry: false,
    gcTime: 0,
  });

export const useUpdateEmployee = (id) =>
  useToastMutation({
    mutationFn: (body) => employeeService.update(id, body),
    invalidateKeys: [employeeKeys.all],
    messages: {
      loading: "Saving changes…",
      success: "Successfully updated employee",
      error: "Failed to update employee",
    },
  });


// SEARCH FUNCTION
export function useEmployeeSearch(q) {
  const { data, isPending } = useEmployees({ page: 0, size: 20, q });
  return {
    isPending,
    items: (data?.content ?? []).map((e) => ({
      id: e.id,
      title: e.name,
      sub: [e.employeeNumber, e.department].filter(Boolean).join(" · "),
    })),
  };
}
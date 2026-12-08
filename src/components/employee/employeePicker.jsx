import { useEmployees } from "@/hooks/useEmployees";

// Maps an employee (list or detail response) to the item shape EntityCombobox expects.
export const toEmployeeItem = (e) => ({
  id: e.id,
  title: e.name,
  sub: [e.employeeNumber, e.position].filter(Boolean).join(" · "),
  employeeNumber: e.employeeNumber,
});

export const employeePicker = {
  placeholder: "Search by name or employee no.",
  useSearch: (q) => {
    const { data, isPending } = useEmployees({ page: 0, size: 10, q });
    return { items: (data?.content ?? []).map(toEmployeeItem), isPending };
  },
};
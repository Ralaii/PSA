import { useState } from "react";
import { useNavigate } from "react-router";
import { useForm } from "react-hook-form";
import { useUpdateEmployee } from "@/hooks/useEmployees";
import { errorMessage, errorStatus } from "@/utils/apiError";
import {
  buildPatch,
  tabHas,
  TAB_FIELDS,
} from "@/config/employee/employeeEditForm";
import { toFormValues } from "@/config/employee/employeeEditFormRule";

// Owns the form, tab state, and submit flow for the edit page.
export function useEmployeeEditForm(employee, id) {
  const navigate = useNavigate();
  const update = useUpdateEmployee(id);
  const [tab, setTab] = useState("general");

  const form = useForm({ defaultValues: toFormValues(employee) });
  const { handleSubmit, setError, formState: { errors, dirtyFields } } = form;

  const dirtyCount = Object.keys(dirtyFields).length;
  const back = () => navigate(`/employee/${id}`);

  const onSubmit = handleSubmit(
    async (values) => {
      const body = buildPatch(values, dirtyFields);
      if (Object.keys(body).length === 0) return back();
      try {
        await update.mutateAsync(body);
        back();
      } catch (err) {
        if (errorStatus(err) === 409 && /email/i.test(errorMessage(err))) {
          setError("email", { type: "server", message: errorMessage(err) });
          setTab("general");
        }
      }
    },
    (errs) => {
      const first = Object.keys(TAB_FIELDS).find((t) => tabHas(errs, t));
      if (first) setTab(first);
    }
  );

  const getTone = (t) =>
    tabHas(errors, t) ? "error" : tabHas(dirtyFields, t) ? "dirty" : null;

  return {
    form,
    tab,
    setTab,
    getTone,
    dirtyCount,
    saving: update.isPending,
    back,
    onSubmit,
  };
}
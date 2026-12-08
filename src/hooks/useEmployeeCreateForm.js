import { useNavigate } from "react-router";
import { useForm } from "react-hook-form";
import { useCreateEmployee } from "@/hooks/useEmployees";
import { errorMessage, errorStatus } from "@/utils/apiError";
import { tabHas } from "@/config/employee/employeeEditForm";
import {
  CREATE_TAB_FIELDS,
  EMPTY_CREATE_VALUES,
  buildCreateBody,
  conflictField,
  sectionOf,
} from "@/config/employee/employeeCreateForm";

// Owns the form and submit flow for the Add Employee page.
// `scrollTo` comes from the page's scroll spy, so errors bring their section into view.
export function useEmployeeCreateForm(scrollTo) {
  const navigate = useNavigate();
  const create = useCreateEmployee();

  const form = useForm({ defaultValues: EMPTY_CREATE_VALUES });
  const { handleSubmit, setError, formState: { errors, dirtyFields } } = form;

  const dirtyCount = Object.keys(dirtyFields).length;
  const back = () => navigate("/employee");

  const onSubmit = handleSubmit(
    async (values) => {
      try {
        const created = await create.mutateAsync(buildCreateBody(values));
        navigate(`/employee/${created.id}`, { replace: true });
      } catch (err) {
        // the toast already shows the message; also mark the field it is about
        const field = errorStatus(err) === 409 ? conflictField(errorMessage(err)) : null;
        if (field) {
          setError(field, { type: "server", message: errorMessage(err) }, { shouldFocus: true });
          scrollTo(sectionOf(field));
        }
      }
    },
    (errs) => {
      const first = Object.keys(CREATE_TAB_FIELDS).find((t) => tabHas(errs, t, CREATE_TAB_FIELDS));
      if (first) scrollTo(first);
    }
  );

  const getTone = (t) =>
    tabHas(errors, t, CREATE_TAB_FIELDS) ? "error"
      : tabHas(dirtyFields, t, CREATE_TAB_FIELDS) ? "dirty"
        : null;

  return {
    form,
    getTone,
    dirtyCount,
    saving: create.isPending,
    back,
    onSubmit,
  };
}

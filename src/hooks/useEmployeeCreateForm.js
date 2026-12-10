import { useNavigate } from "react-router";
import { useForm } from "react-hook-form";
import { useQueryClient } from "@tanstack/react-query";
import { toast } from "sonner";
import { useCreateEmployee } from "@/hooks/useEmployees";
import { contractKeys } from "@/hooks/useContracts";
import { fileKeys } from "@/hooks/useFiles";
import { contractService } from "@/services/contractService";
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
  const queryClient = useQueryClient();

  const form = useForm({ defaultValues: EMPTY_CREATE_VALUES });
  const { handleSubmit, setError, formState: { errors, dirtyFields } } = form;

  const dirtyCount = Object.keys(dirtyFields).length;
  const back = () => navigate("/employee");

  const onSubmit = handleSubmit(
    async (values) => {
      try {
        const { contractFile, ...fields } = values;
        const created = await create.mutateAsync(buildCreateBody(fields));
        if (contractFile) {
          await attachFirstContract(created.id, contractFile);
          navigate(`/employee/${created.id}?tab=contracts`, { replace: true });
        } else {
          navigate(`/employee/${created.id}`, { replace: true });
        }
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

  // The employee is created with their first contract; the scan goes onto that contract. If the
  // upload fails the employee still exists, so say where to finish it instead of failing the form.
  const attachFirstContract = async (employeeId, file) => {
    const id = toast.loading("Uploading the contract file…");
    try {
      const { contracts = [] } = await contractService.forEmployee(employeeId);
      if (!contracts[0]) throw new Error("No contract was created.");
      await contractService.uploadFile(employeeId, contracts[0].id, file);
      toast.success("Contract file uploaded", { id });
    } catch (err) {
      toast.error(`Employee created, but the contract file wasn't uploaded (${errorMessage(err)}). Upload it from their Contracts tab.`, { id, duration: 10_000 });
    } finally {
      queryClient.invalidateQueries({ queryKey: contractKeys.all });
      queryClient.invalidateQueries({ queryKey: fileKeys.all });
    }
  };

  const getTone = (t) =>
    tabHas(errors, t, CREATE_TAB_FIELDS) ? "error"
      : tabHas(dirtyFields, t, CREATE_TAB_FIELDS) ? "dirty"
        : null;

  return {
    form,
    getTone,
    dirtyCount,
    saving: create.isPending || form.formState.isSubmitting,
    back,
    onSubmit,
  };
}

import { useState } from "react";
import EntityCombobox from "@/components/ui/EntityCombobox";
import { Field } from "@/components/employeeEdit/FormField";
import { employeePicker } from "@/components/employee/employeePicker";
import { useContracts } from "@/hooks/useContracts";
import ContractFormDialog from "./ContractFormDialog";

const maxDate = (a, b) => (!a ? b : !b ? a : a > b ? a : b);

/**
 * Contracts page › Add contract: choose the employee, then the usual contract form. Their
 * contracts load first, so the start date suggestion and the rehire warning work as they do
 * on the employee's own Contracts tab.
 */
function NewContractDialog({ open, onOpenChange }) {
  const [picked, setPicked] = useState(null);
  const { data, isPending, isError } = useContracts(picked?.id, { enabled: !!picked });

  const contracts = data?.contracts ?? [];
  const latestEnd = contracts.reduce((end, c) => maxDate(end, c.effectiveEndDate), null);

  const close = (o) => {
    if (!o) setPicked(null); // start fresh next time
    onOpenChange(o);
  };

  const hint = !picked
    ? "Search by name or employee no. The rest of the form opens once you choose."
    : isError
      ? "Couldn't load this person's contracts. Choose them again to retry."
      : isPending
        ? "Loading their contracts…"
        : undefined;

  return (
    <ContractFormDialog
      open={open}
      onOpenChange={close}
      employeeId={picked?.id}
      latestEnd={latestEnd}
      rehireFlags={data?.rehireFlags ?? []}
      locked={!picked || isPending || isError}
      picker={
        <Field label="Employee" htmlFor="contract-employee" hint={hint}>
          <EntityCombobox id="contract-employee" picker={employeePicker} value={picked} onChange={setPicked} autoFocus />
        </Field>
      }
    />
  );
}

export default NewContractDialog;

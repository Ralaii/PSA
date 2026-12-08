import { useState } from "react";
import { useSearchParams } from "react-router";
import { useEmployee } from "@/hooks/useEmployees";
import EntityCombobox from "@/components/ui/EntityCombobox";
import { Field, FieldLabel } from "@/components/ui/form-field";
import { CoeWorkspace } from "@/components/layout/CoeInput";
import { employeePicker, toEmployeeItem } from "./employeePicker";

function CoeTab() {
  const [params, setParams] = useSearchParams();
  const employeeId = params.get("employee");

  const { data: employee } = useEmployee(employeeId);

  const [picked, setPicked] = useState(null);
  const value = employee ? toEmployeeItem(employee) : picked;

  const handleChange = (item) => {
    setPicked(item);
    setParams((prev) => {
      const next = new URLSearchParams(prev);
      if (item) next.set("employee", item.id);
      else next.delete("employee");
      return next;
    }, { replace: true });
  };

  const picker = (
    <Field>
      <FieldLabel htmlFor="coe-employee">Employee</FieldLabel>
      <EntityCombobox
        id="coe-employee"
        picker={employeePicker}
        value={value}
        onChange={handleChange}
      />
    </Field>
  );

  return (
    // Fills the screen below the toolbar. Tweak 13rem if the preview is cut off or leaves a gap.
    <div className="flex h-[calc(100dvh-13rem)] min-h-[560px] flex-col">
      <CoeWorkspace
        key={employee?.employeeNumber ?? "none"}
        employeeNumber={employee?.employeeNumber ?? null}
        picker={picker}
        formFirst
      />
    </div>
  );
}

export default CoeTab;
import Panel from "../ui/Panel";
import Field from "../ui/Field";

function EmployeeGovIdsContent({ employee }) {
  return (
    <Panel title="Government IDs">
      <dl className="grid grid-cols-1 gap-x-8 gap-y-4 sm:grid-cols-2">
        <Field label="Pag-IBIG" value={employee?.pagibigNum} mono copyable />
        <Field label="PhilHealth" value={employee?.philhealthNum} mono copyable />
        <Field label="PhilSys" value={employee?.philsysNum} mono copyable />
        <Field label="TIN" value={employee?.tinNum} mono copyable />
      </dl>
    </Panel>
  );
}

export default EmployeeGovIdsContent;

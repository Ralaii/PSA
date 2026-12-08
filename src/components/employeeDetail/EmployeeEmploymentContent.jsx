import Panel from "../ui/Panel";
import Field from "../ui/Field";
import { formatDate, formatEnum } from "@/lib/format";
import { SEPARATION_LABEL, getEmployeeStatus } from "@/config/employee/employeeStatus";

function EmployeeEmploymentContent({ employee }) {
  const separationLabel = SEPARATION_LABEL[employee?.status];

  return (
    <Panel title="Employment Information">
      <dl className="grid grid-cols-1 gap-x-8 gap-y-4 sm:grid-cols-2">
        <Field label="Employee no." value={employee?.employeeNumber} mono copyable />
        <Field label="Employment status" value={getEmployeeStatus(employee?.status).label} />
        <Field label="Position" value={employee?.position} />
        <Field label="Employment type" value={formatEnum(employee?.category)} />
        <Field label="Department" value={employee?.department} />
        <Field label="Branch" value={employee?.branch?.name} />
        <Field label="Branch location" value={employee?.branch?.location} />
        <Field label="Date hired" value={formatDate(employee?.hireDate)} />
        {separationLabel && (
          <>
            <Field label={separationLabel} value={formatDate(employee?.separatedAt)} />
            <Field label="Separation reason" value={employee?.separationReason} />
          </>
        )}
      </dl>
    </Panel>
  );
}

export default EmployeeEmploymentContent;

import { useState } from "react";
import { useNavigate, useParams, useSearchParams } from "react-router";
import { useEmployee } from "../hooks/useEmployees";
import EmployeeDetailToolbar from "../components/employeeDetail/EmployeeDetailToolbar";
import EmployeeHeaderSection from "../components/employeeDetail/EmployeeHeaderSection";
import { EmployeeDetailSkeleton } from "@/components/skeleton/employee/EmployeeDetailSkeleton";
import { EmployeeErrorCard } from "@/components/error/EmployeeErrorCard";
import CoeInput from "@/components/layout/CoeInput";
import EmployeeDetailTabs from "@/components/employeeDetail/EmployeeDetailTabs";
import EmployeeNumberDialog from "@/components/employeeDetail/EmployeeNumberDialog";

function EmployeeDetail() {
  const { id } = useParams();
  const navigate = useNavigate();
  const { data: employee, isPending, isError, error } = useEmployee(id);
  const [coeOpen, setCoeOpen] = useState(false);
  const [numberOpen, setNumberOpen] = useState(false);
  const [, setSearchParams] = useSearchParams();
  const showContracts = () =>
    setSearchParams((prev) => {
      const next = new URLSearchParams(prev);
      next.set("tab", "contracts");
      return next;
    }, { replace: true });

  if (isPending) return <EmployeeDetailSkeleton />;
  if (isError) return <EmployeeErrorCard error={error} />;

  return (
    <>
      <EmployeeDetailToolbar
        employee={employee}
        onEdit={() => navigate(`/employee/${employee.id}/edit`)}
        onPreviewCoe={() => setCoeOpen(true)}
        onViewContract={showContracts}
        onChangeNumber={() => setNumberOpen(true)}
      />

      <CoeInput
        open={coeOpen}
        onOpenChange={setCoeOpen}
        employeeNumber={employee.employeeNumber}
      />

      <EmployeeNumberDialog open={numberOpen} onOpenChange={setNumberOpen} employee={employee} />

      <div className="mx-4 mt-4">
        <EmployeeHeaderSection employee={employee} />

        <EmployeeDetailTabs employee={employee} />
      </div>
    </>
  );
}

export default EmployeeDetail;
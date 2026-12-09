import { useState } from "react";
import { useNavigate, useSearchParams } from "react-router";
import { FileText, FileSignature, Hash, Pencil } from "lucide-react";
import { useMyEmployee } from "@/hooks/useEmployees";
import { useMe } from "@/hooks/useMe";
import { ROLE_LABEL } from "@/config/constant/role";
import { Toolbar } from "@/components/ui/Toolbar";
import ActionButton from "@/components/ui/ActionButton";
import Card from "@/components/ui/Card";
import CoeInput from "@/components/layout/CoeInput";
import EmployeeHeaderSection from "@/components/employeeDetail/EmployeeHeaderSection";
import EmployeeDetailTabs from "@/components/employeeDetail/EmployeeDetailTabs";
import EmployeeNumberDialog from "@/components/employeeDetail/EmployeeNumberDialog";
import { EmployeeDetailSkeleton } from "@/components/skeleton/employee/EmployeeDetailSkeleton";
import MyEmailCard from "@/components/profile/MyEmailCard";
import SignInSecurityCard from "@/components/profile/SignInSecurityCard";

// My Profile: HR and Admins are employees too, so this is their own Employee Detail.
function Profile() {
  const navigate = useNavigate();
  const { data: me } = useMe();
  const { data: employee, isPending, isError, error } = useMyEmployee();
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

  if (isError) {
    const notLinked = error?.status === 404;
    return (
      <>
      <MyEmailCard />
      <SignInSecurityCard />
      <Card className="mx-4 mt-4 flex flex-col items-center px-6 py-12 text-center">
        <p className="text-sm font-semibold text-zinc-900 dark:text-zinc-100">
          {notLinked ? "No employee record yet" : "Your profile couldn't be loaded"}
        </p>
        <p className="mt-1 max-w-md text-sm text-zinc-500 dark:text-zinc-400">
          {notLinked
            ? `You're signed in as ${me?.name ?? "this account"} (${ROLE_LABEL[me?.role] ?? me?.role ?? "staff"}), but the account isn't linked to anyone in Employees. It's linked once an employee record uses the same person.`
            : (error?.response?.data?.message ?? error?.message ?? "Something went wrong")}
        </p>
      </Card>
      </>
    );
  }

  return (
    <>
      <Toolbar
        left={
          <>
            <span className="px-2 text-sm font-semibold">My Profile</span>
            <span className="mx-1 h-5 w-px bg-zinc-200 dark:bg-zinc-700" />
            <ActionButton icon={FileText} label="Generate COE" onClick={() => setCoeOpen(true)} />
            <ActionButton icon={FileSignature} label="View Contracts" onClick={showContracts} />
            <ActionButton icon={Hash} label="Change Number" onClick={() => setNumberOpen(true)} />
          </>
        }
        right={
          <ActionButton
            icon={Pencil}
            label="Edit My Details"
            onClick={() => navigate(`/employee/${employee.id}/edit`)}
          />
        }
      />

      <CoeInput open={coeOpen} onOpenChange={setCoeOpen} employeeNumber={employee.employeeNumber} />
      <EmployeeNumberDialog open={numberOpen} onOpenChange={setNumberOpen} employee={employee} />

      <MyEmailCard />
      <SignInSecurityCard />

      <div className="mx-4 mt-4">
        <EmployeeHeaderSection employee={employee} />
        <EmployeeDetailTabs employee={employee} />
      </div>
    </>
  );
}

export default Profile;

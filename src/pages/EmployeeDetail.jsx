import { useState } from "react";
import { useNavigate, useParams, useSearchParams } from "react-router";
import { useEmployee } from "../hooks/useEmployees";
import EmployeeDetailToolbar from "../components/employeeDetail/EmployeeDetailToolbar";
import EmployeeHeaderSection from "../components/employeeDetail/EmployeeHeaderSection";
import EmployeeProjectsContent from "../components/employeeDetail/EmployeeProjectsContent";
import { EmployeeDetailSkeleton } from "@/components/skeleton/employee/EmployeeDetailSkeleton";
import { EmployeeErrorCard } from "@/components/error/EmployeeErrorCard";
import CoeInput from "@/components/layout/CoeInput";
import ContractDialog from "@/components/employeeDetail/ContractDialog";
import { Tabs, TabsList, TabsTrigger, TabsContent } from "@/components/ui/tabs";
import EmployeeEmploymentContent from "../components/employeeDetail/EmployeeEmploymentContent";
import EmployeeProfileContent from "@/components/employeeDetail/EmployeeProfileContent";
import EmployeeGovIdsContent from "../components/employeeDetail/EmployeeGovIdsContent";
import EmployeeEducationContent from "../components/employeeDetail/EmployeeEducationContent";

const TAB_VALUES = new Set(["general", "employment", "education", "gov-ids", "projects"]);

const triggerClass = [
  "h-auto flex-none gap-2 px-3 py-3.5 focus-visible:ring-inset",
  "group-data-horizontal/tabs:after:bottom-0 after:bg-blue-600 dark:after:bg-zinc-200",
  "data-active:text-blue-600 dark:data-active:text-zinc-100 cursor-pointer",
].join(" ");

function EmployeeDetail() {
  const { id } = useParams();
  const navigate = useNavigate();
  const { data: employee, isPending, isError, error } = useEmployee(id);
  const [coeOpen, setCoeOpen] = useState(false);
  const [contractOpen, setContractOpen] = useState(false);

  const [searchParams, setSearchParams] = useSearchParams();
  const requestedTab = searchParams.get("tab");
  const activeTab = TAB_VALUES.has(requestedTab) ? requestedTab : "general";

  const handleTabChange = (value) => {
    setSearchParams(
      (prev) => {
        const next = new URLSearchParams(prev);
        next.set("tab", value);
        return next;
      },
      { replace: true }
    );
  };

  if (isPending) return <EmployeeDetailSkeleton />;
  if (isError) return <EmployeeErrorCard error={error} />;

  const projects = employee.projects ?? [];
  const education = employee.education ?? [];

  const tabs = [
    {
      value: "general",
      label: "General",
      content: <EmployeeProfileContent employee={employee} />,
    },
    {
      value: "employment",
      label: "Employment",
      content: <EmployeeEmploymentContent employee={employee} />,
    },
    {
      value: "education",
      label: "Education",
      count: education.length,
      content: <EmployeeEducationContent education={education} />,
    },
    {
      value: "gov-ids",
      label: "Government IDs",
      content: <EmployeeGovIdsContent employee={employee} />,
    },
    {
      value: "projects",
      label: "Projects",
      count: projects.length,
      content: <EmployeeProjectsContent projects={projects} />,
    },
  ];

  return (
    <>
      <EmployeeDetailToolbar
        employee={employee}
        onEdit={() => navigate(`/employee/${employee.id}/edit`)}
        onPreviewCoe={() => setCoeOpen(true)}
        onViewContract={() => setContractOpen(true)}
      />

      <CoeInput
        open={coeOpen}
        onOpenChange={setCoeOpen}
        employeeNumber={employee.employeeNumber}
      />

      <ContractDialog
        open={contractOpen}
        onOpenChange={setContractOpen}
        employee={employee}
      />

      <div className="mx-4 mt-4">
        <EmployeeHeaderSection employee={employee} />

        <Tabs value={activeTab} onValueChange={handleTabChange} className="mt-4">
          <TabsList
            variant="line"
            className="w-full justify-start gap-4 overflow-x-auto overflow-y-hidden border-b p-0 px-2 group-data-horizontal/tabs:h-auto [scrollbar-width:none] [&::-webkit-scrollbar]:hidden"
          >
            {tabs.map((t) => (
              <TabsTrigger key={t.value} value={t.value} className={triggerClass}>
                {t.label}
                {t.count != null && (
                  <span className="min-w-5 rounded-full bg-zinc-200 px-1.5 text-center text-xs tabular-nums leading-5 text-zinc-600 dark:bg-zinc-800 dark:text-zinc-300">
                    {t.count}
                  </span>
                )}
              </TabsTrigger>
            ))}
          </TabsList>

          {tabs.map((t) => (
            <TabsContent key={t.value} value={t.value} className="pt-4">
              {t.content}
            </TabsContent>
          ))}
        </Tabs>
      </div>
    </>
  );
}

export default EmployeeDetail;
import { useSearchParams } from "react-router";
import { Tabs, TabsList, TabsTrigger, TabsContent } from "@/components/ui/tabs";
import EmployeeProfileContent from "./EmployeeProfileContent";
import EmployeeEmploymentContent from "./EmployeeEmploymentContent";
import EmployeeEducationContent from "./EmployeeEducationContent";
import EmployeeGovIdsContent from "./EmployeeGovIdsContent";
import EmployeeProjectsContent from "./EmployeeProjectsContent";
import EmployeeContractsContent from "@/components/contracts/EmployeeContractsContent";
import EmployeeCoeRequestsContent from "./EmployeeCoeRequestsContent";
import { useCoeRequests } from "@/hooks/useHr";

const TAB_VALUES = new Set(["general", "employment", "contracts", "coe-requests", "education", "gov-ids", "projects"]);

const triggerClass = [
  "h-auto flex-none gap-2 px-3 py-3.5 focus-visible:ring-inset",
  "group-data-horizontal/tabs:after:bottom-0 after:bg-blue-600 dark:after:bg-zinc-200",
  "data-active:text-blue-600 dark:data-active:text-zinc-100 cursor-pointer",
].join(" ");

// General / Employment / Contracts / COE Requests / Education / Government IDs / Projects, shared by
// Employee Detail and My Profile. The open tab lives in ?tab= so it survives reloads.
function EmployeeDetailTabs({ employee }) {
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

  const projects = employee.projects ?? [];
  // same query as the tab's list, so the count costs no extra request
  const { data: coeRequests } = useCoeRequests(employee.employeeNumber);
  const education = employee.education ?? [];

  const tabs = [
    { value: "general", label: "General", content: <EmployeeProfileContent employee={employee} /> },
    { value: "employment", label: "Employment", content: <EmployeeEmploymentContent employee={employee} /> },
    { value: "contracts", label: "Contracts", content: <EmployeeContractsContent employee={employee} /> },
    {
      value: "coe-requests",
      label: "COE Requests",
      count: coeRequests?.length,
      content: <EmployeeCoeRequestsContent employeeNumber={employee.employeeNumber} />,
    },
    {
      value: "education",
      label: "Education",
      count: education.length,
      content: <EmployeeEducationContent education={education} />,
    },
    { value: "gov-ids", label: "Government IDs", content: <EmployeeGovIdsContent employee={employee} /> },
    {
      value: "projects",
      label: "Projects",
      count: projects.length,
      content: <EmployeeProjectsContent projects={projects} />,
    },
  ];

  return (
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
  );
}

export default EmployeeDetailTabs;

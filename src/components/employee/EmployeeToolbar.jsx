import { BsChevronLeft, BsChevronRight } from "react-icons/bs";
import { Plus } from "lucide-react";
import { Toolbar, ToolButton } from "../ui/Toolbar";
import ActionButton from "../ui/ActionButton";
import ToolbarSearch from "../ui/ToolbarSearch";
import { Tabs, TabsList, TabsTrigger } from "@/components/ui/tabs";
import { pillTabClass as tabClass } from "@/components/ui/pillTabs";
import { EMPLOYEE_TABS } from "@/config/employee/employeeTabs";


// tabs that list rows: they get the page search and the pager
const LIST_TABS = new Set(["records", "service", "coe-log"]);
const SEARCH_PLACEHOLDER = {
  "coe-log": "Search name, employee no., COE or ref no.",
};

function EmployeeToolbar({ tab, onTabChange, pager, disabled = false, onAdd, search, onSearch }) {
  const isList = LIST_TABS.has(tab);
  return (
    <Toolbar
      left={
        <>
          {isList && onSearch && (
            <>
              <ToolbarSearch value={search} onChange={onSearch} label="Search employees"
                placeholder={SEARCH_PLACEHOLDER[tab] ?? "Search name, employee no. or position"} className="w-56 lg:w-72" />
              <span className="mx-1 h-5 w-px shrink-0 bg-zinc-200 dark:bg-zinc-700" aria-hidden="true" />
            </>
          )}
          <Tabs value={tab} onValueChange={onTabChange}>
            <TabsList className="h-auto gap-1.5 bg-transparent p-0">
              {EMPLOYEE_TABS.map((t) => (
                <TabsTrigger key={t.value} value={t.value} className={tabClass}>
                  {t.label}
                </TabsTrigger>
              ))}
            </TabsList>
          </Tabs>
        </>
      }
      right={
        isList && (
          <>
            {tab === "records" && <ActionButton icon={Plus} label="Add New Employee" onClick={onAdd} />}

            {pager && (
              <>
                <span className="hidden px-2 text-xs tabular-nums text-zinc-500 sm:inline">
                  {pager.rangeStart} - {pager.end} of {pager.total}
                </span>
                <ToolButton
                  icon={<BsChevronLeft />}
                  label="Newer"
                  onClick={pager.prev}
                  disabled={!pager.hasPrev || disabled}
                />
                <ToolButton
                  icon={<BsChevronRight />}
                  label="Older"
                  onClick={pager.next}
                  disabled={!pager.hasNext || disabled}
                />
              </>
            )}
          </>
        )
      }
    />
  );
}

export default EmployeeToolbar;

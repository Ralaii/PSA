import { BsChevronLeft, BsChevronRight } from "react-icons/bs";
import { Plus } from "lucide-react";
import { Toolbar, ToolButton } from "../ui/Toolbar";
import ActionButton from "../ui/ActionButton";
import { Tabs, TabsList, TabsTrigger } from "@/components/ui/tabs";
import { pillTabClass as tabClass } from "@/components/ui/pillTabs";
import { EMPLOYEE_TABS } from "@/config/employee/employeeTabs";


function EmployeeToolbar({ tab, onTabChange, pager, disabled = false, onAdd }) {
  return (
    <Toolbar
      left={
        <Tabs value={tab} onValueChange={onTabChange}>
          <TabsList className="h-auto gap-1.5 bg-transparent p-0">
            {EMPLOYEE_TABS.map((t) => (
              <TabsTrigger key={t.value} value={t.value} className={tabClass}>
                {t.label}
              </TabsTrigger>
            ))}
          </TabsList>
        </Tabs>
      }
      right={
        tab === "records" && (
          <>
            <ActionButton icon={Plus} label="Add New Employee" onClick={onAdd} />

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

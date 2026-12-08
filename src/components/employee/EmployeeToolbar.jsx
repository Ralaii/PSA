import { BsChevronLeft, BsChevronRight } from "react-icons/bs";
import { Plus } from "lucide-react";
import { Toolbar, ToolButton } from "../ui/Toolbar";
import ActionButton from "../ui/ActionButton";
import { Tabs, TabsList, TabsTrigger } from "@/components/ui/tabs";

export const EMPLOYEE_TABS = [
  { value: "records", label: "Records" },
  { value: "coe", label: "COE" },
];

// Pill tabs: no track behind them, active tab gets a soft filled background.
const tabClass = [
  "h-auto flex-none cursor-pointer rounded-lg border-0 px-4 py-2 text-sm font-medium shadow-none",
  "text-zinc-500 hover:text-zinc-900 dark:text-zinc-400 dark:hover:text-zinc-100",
  "data-active:bg-zinc-200 data-active:text-zinc-900 data-active:shadow-none",
  "dark:data-active:bg-zinc-800 dark:data-active:text-white",
].join(" ");

function EmployeeToolbar({ tab, onTabChange, pager, onPrev, onNext, onAdd }) {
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
        tab === "records" && pager && (
          <>
            <ActionButton icon={Plus} label="Add New Employee" onClick={onAdd} />

            <span className="hidden px-2 text-xs text-zinc-500 sm:inline">
              {pager.start + 1} - {pager.end} of {pager.total}
            </span>
            <ToolButton icon={<BsChevronLeft />} label="Newer" onClick={onPrev} disabled={!pager.hasPrev} />
            <ToolButton icon={<BsChevronRight />} label="Older" onClick={onNext} disabled={!pager.hasNext} />
          </>
        )
      }
    />
  );
}

export default EmployeeToolbar;
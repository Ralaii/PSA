import { BsChevronLeft, BsChevronRight } from "react-icons/bs";
import { Plus } from "lucide-react";
import { Toolbar, ToolButton } from "../ui/Toolbar";
import ActionButton from "../ui/ActionButton";
import { Tabs, TabsList, TabsTrigger } from "@/components/ui/tabs";
import { pillTabClass } from "@/components/ui/pillTabs";
import { STATUS_TABS } from "@/config/projectStatus";

function ProjectToolbar({ status, onStatusChange, counts, pager, disabled = false, onAddProject }) {
  return (
    <Toolbar
      left={
        <Tabs value={status} onValueChange={onStatusChange}>
          <TabsList className="h-auto gap-1 bg-transparent p-0">
            {STATUS_TABS.map((t) => (
              <TabsTrigger key={t.value} value={t.value} className={`group ${pillTabClass} gap-2 px-3`}>
                {t.label}
                <span className="text-xs tabular-nums text-zinc-400 group-data-active:text-zinc-600 dark:text-zinc-500 dark:group-data-active:text-zinc-300">
                  {counts[t.value] ?? 0}
                </span>
              </TabsTrigger>
            ))}
          </TabsList>
        </Tabs>
      }
      right={
        <>
          <ActionButton icon={Plus} label="Add New Project" onClick={onAddProject} />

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
      }
    />
  );
}

export default ProjectToolbar;

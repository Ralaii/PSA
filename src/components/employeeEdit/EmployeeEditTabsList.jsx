import { Tabs, TabsList, TabsTrigger } from "@/components/ui/tabs";
import { EDIT_SECTIONS } from "@/config/employee/employeeEditSections";

function TabDot({ tone }) {
  if (!tone) return null;
  return (
    <span
      aria-hidden="true"
      className={`ml-1.5 inline-block size-1.5 rounded-full ${tone === "error" ? "bg-destructive" : "bg-amber-500"}`}
    />
  );
}

function EmployeeEditTabsList({ value, onChange, getTone, sections = EDIT_SECTIONS }) {
  return (
    <nav
      aria-label="Employee sections"
      className="sticky overflow-x-auto no-scrollbar top-11 z-10 -mx-3 h-12 border-b border-zinc-200/60 bg-zinc-100 sm:top-8 sm:-mx-6 dark:border-zinc-800/60 dark:bg-zinc-900"
    >
      <div className="px-3 sm:px-6">
        <Tabs value={value} onValueChange={onChange}>
          <TabsList variant="line">
            {sections.map((s) => (
              <TabsTrigger key={s.value} value={s.value}>
                {s.label}
                <TabDot tone={getTone(s.value)} />
              </TabsTrigger>
            ))}
          </TabsList>
        </Tabs>
      </div>
    </nav>
  );
}

export default EmployeeEditTabsList;
import { useSearchParams } from "react-router";
import { Tabs, TabsList, TabsTrigger } from "@/components/ui/tabs";
import { pillTabClass } from "@/components/ui/pillTabs";
import { useMe } from "@/hooks/useMe";
import { ADMIN_ROLES, STAFF_ROLES } from "@/config/constant/role";
import PositionsTab from "./PositionsTab";
import BranchesTab from "./BranchesTab";

// Lists other screens pick from. Hidden per role like the Settings tabs; the backend enforces the same.
const LISTS = [
  { value: "positions", label: "Positions", roles: STAFF_ROLES, render: () => <PositionsTab /> },
  { value: "branches", label: "Branches", roles: ADMIN_ROLES, render: () => <BranchesTab /> },
];

function MasterlistTab() {
  const { data: me } = useMe();
  const lists = LISTS.filter((l) => l.roles.includes(me?.role));

  // ?tab=masterlist&list=branches, so the choice survives a reload
  const [params, setParams] = useSearchParams();
  const current = lists.find((l) => l.value === params.get("list")) ?? lists[0];

  const onChange = (value) =>
    setParams((prev) => {
      const next = new URLSearchParams(prev);
      next.set("list", value);
      return next;
    }, { replace: true });

  if (!current) return null;

  return (
    <div className="space-y-4">
      {lists.length > 1 && (
        <Tabs value={current.value} onValueChange={onChange}>
          <TabsList className="h-auto gap-1 rounded-lg bg-transparent p-0">
            {lists.map((l) => (
              <TabsTrigger key={l.value} value={l.value} className={`${pillTabClass} px-3 py-1.5`}>
                {l.label}
              </TabsTrigger>
            ))}
          </TabsList>
        </Tabs>
      )}
      <div role="tabpanel" aria-label={current.label}>
        {current.render()}
      </div>
    </div>
  );
}

export default MasterlistTab;

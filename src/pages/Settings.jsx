import { useSearchParams } from "react-router";
import { BsGear } from "react-icons/bs";
<<<<<<< HEAD
import { Database, History, ListTree, PenLine, UserCog } from "lucide-react";
=======
import { Briefcase, Database, History, PenLine, UserCog } from "lucide-react";
>>>>>>> c23e289e28cf962de4bba4d642666b892086edb1
import { Tabs, TabsList, TabsTrigger } from "@/components/ui/tabs";
import { pillTabClass } from "@/components/ui/pillTabs";
import { useMe } from "@/hooks/useMe";
import { ROLE } from "@/config/constant/role";
import PreferencesTab from "@/components/settings/PreferencesTab";
import CoeSignatoryTab from "@/components/settings/CoeSignatoryTab";
<<<<<<< HEAD
import MasterlistTab from "@/components/settings/MasterlistTab";
=======
import PositionsTab from "@/components/settings/PositionsTab";
>>>>>>> c23e289e28cf962de4bba4d642666b892086edb1
import AuditTrailTab from "@/components/settings/AuditTrailTab";
import AccountsTab from "@/components/settings/AccountsTab";
import BackupTab from "@/components/settings/BackupTab";

const STAFF = [ROLE.HR, ROLE.ADMIN];
const ADMIN = [ROLE.ADMIN];

// Tabs a role doesn't have are hidden; the backend enforces the same rules.
const TABS = [
  { value: "preferences", label: "Preferences", icon: BsGear, roles: STAFF, render: () => <PreferencesTab /> },
  { value: "coe", label: "COE signatory", icon: PenLine, roles: STAFF, render: () => <CoeSignatoryTab /> },
<<<<<<< HEAD
  // Positions (HR + Admin) and Branches (Admin only), as inner tabs
  { value: "masterlist", label: "Masterlist", icon: ListTree, roles: STAFF, render: () => <MasterlistTab /> },
=======
  { value: "positions", label: "Positions", icon: Briefcase, roles: STAFF, render: () => <PositionsTab /> },
>>>>>>> c23e289e28cf962de4bba4d642666b892086edb1
  { value: "audit", label: "Audit trail", icon: History, roles: ADMIN, render: () => <AuditTrailTab /> },
  { value: "accounts", label: "Accounts", icon: UserCog, roles: ADMIN, render: () => <AccountsTab /> },
  { value: "backup", label: "Backup", icon: Database, roles: ADMIN, render: () => <BackupTab /> },
];

function Settings() {
  const { data: me } = useMe();
  const tabs = TABS.filter((t) => t.roles.includes(me?.role));

  const [params, setParams] = useSearchParams();
<<<<<<< HEAD
  // old links to ?tab=positions open the Positions list inside Masterlist
  const requested = params.get("tab") === "positions" ? "masterlist" : params.get("tab");
=======
  const requested = params.get("tab");
>>>>>>> c23e289e28cf962de4bba4d642666b892086edb1
  const current = tabs.find((t) => t.value === requested) ?? tabs[0];

  const onTabChange = (value) =>
    setParams((prev) => {
      const next = new URLSearchParams(prev);
      next.set("tab", value);
<<<<<<< HEAD
      next.delete("list"); // the inner Masterlist tab starts on its first list
=======
>>>>>>> c23e289e28cf962de4bba4d642666b892086edb1
      return next;
    }, { replace: true });

  if (!current) return null;

  return (
    <div className="mx-auto w-full max-w-5xl space-y-6 p-4 sm:p-6">
      <Tabs value={current.value} onValueChange={onTabChange}>
        <TabsList className="no-scrollbar h-auto max-w-full gap-1.5 overflow-x-auto bg-transparent p-0">
          {tabs.map((t) => (
            <TabsTrigger key={t.value} value={t.value} className={pillTabClass}>
              {t.label}
            </TabsTrigger>
          ))}
        </TabsList>
      </Tabs>

      <div role="tabpanel" aria-label={current.label}>
        {current.render()}
      </div>
    </div>
  );
}

export default Settings;

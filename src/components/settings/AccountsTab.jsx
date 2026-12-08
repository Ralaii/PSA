import { useState } from "react";
import { Search, UserCog } from "lucide-react";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import {
  Dialog,
  DialogContent,
  DialogDescription,
  DialogFooter,
  DialogHeader,
  DialogTitle,
} from "@/components/ui/dialog";
import Badge from "@/components/ui/Badge";
import { ListSkeleton } from "@/components/skeleton/shared/ListSkeleton";
import { useAccounts, useChangeAccountRole, useChangeAccountStatus } from "@/hooks/useAccounts";
import { errorMessage } from "@/utils/apiError";
import { SettingsSection } from "./SettingsUi";

const STAFF_ROLES = ["HR", "ADMIN"];
const ROLE_LABEL = { HR: "HR", ADMIN: "Admin", USER: "User", APPLICANT: "Applicant" };
const STATUS = {
  ACTIVE: { label: "Active", cls: "bg-emerald-50 text-emerald-700 dark:bg-emerald-950/50 dark:text-emerald-300" },
  SUSPENDED: { label: "Revoked", cls: "bg-red-50 text-red-700 dark:bg-red-950/50 dark:text-red-300" },
  INACTIVE: { label: "Inactive", cls: "bg-zinc-100 text-zinc-600 dark:bg-zinc-800 dark:text-zinc-300" },
  PENDING: { label: "Awaiting approval", cls: "bg-amber-50 text-amber-700 dark:bg-amber-950/50 dark:text-amber-300" },
};

const FILTERS = [
  { value: "staff", label: "Staff", match: (a) => STAFF_ROLES.includes(a.role) },
  { value: "signups", label: "Sign-ups", match: (a) => !STAFF_ROLES.includes(a.role) },
];

const fullName = (a) => [a.firstName, a.lastName].filter((s) => s && s !== "-").join(" ");
const displayName = (a) => fullName(a) || a.username;

const formatDay = (iso) =>
  iso ? new Date(iso).toLocaleDateString("en-US", { month: "short", day: "numeric", year: "numeric" }) : "—";

const selectClass =
  "h-9 cursor-pointer rounded-lg border border-zinc-300 bg-white px-2 text-sm text-zinc-900 outline-none " +
  "focus:border-zinc-900 focus:ring-2 focus:ring-zinc-900/20 disabled:cursor-not-allowed disabled:opacity-60 " +
  "dark:border-zinc-700 dark:bg-zinc-800 dark:text-zinc-100";

function AccountRow({ account: a, onAsk }) {
  const staff = STAFF_ROLES.includes(a.role);
  const active = a.status === "ACTIVE";
  const status = STATUS[a.status] ?? { label: a.status, cls: STATUS.INACTIVE.cls };
  const selfNote = a.self ? "You can't change your own account" : undefined;

  return (
    <li className="flex flex-wrap items-center gap-x-4 gap-y-2 px-5 py-3">
      <div className="min-w-48 flex-1">
        <p className="truncate font-medium text-zinc-900 dark:text-zinc-100">
          {displayName(a)}
          {a.self && <span className="ml-2 text-xs font-normal text-muted-foreground">(you)</span>}
        </p>
        <p className="truncate text-xs text-muted-foreground">
          {[a.username, a.email].filter(Boolean).join(" · ")} · since {formatDay(a.createdAt)}
        </p>
      </div>

      {staff ? (
        <select
          aria-label={`Role of ${displayName(a)}`}
          title={selfNote}
          value={a.role}
          disabled={a.self}
          onChange={(e) => onAsk({ kind: "role", account: a, role: e.target.value })}
          className={selectClass}
        >
          {STAFF_ROLES.map((r) => (
            <option key={r} value={r}>{ROLE_LABEL[r]}</option>
          ))}
        </select>
      ) : (
        <span className="text-sm text-muted-foreground">{ROLE_LABEL[a.role] ?? a.role}</span>
      )}

      <span className="w-32">
        <Badge cls={status.cls}>{status.label}</Badge>
      </span>

      <div className="flex w-36 justify-end">
        {!staff ? (
          <Button variant="outline" onClick={() => onAsk({ kind: "grant", account: a, role: "HR" })}>
            Give staff access
          </Button>
        ) : active ? (
          <Button
            variant="outline"
            disabled={a.self}
            title={selfNote}
            onClick={() => onAsk({ kind: "status", account: a, status: "SUSPENDED" })}
            className="text-red-600 hover:text-red-700 dark:text-red-400"
          >
            Revoke access
          </Button>
        ) : (
          <Button variant="outline" onClick={() => onAsk({ kind: "status", account: a, status: "ACTIVE" })}>
            Restore access
          </Button>
        )}
      </div>
    </li>
  );
}

function confirmText(ask) {
  const name = displayName(ask.account);
  if (ask.kind === "status" && ask.status === "SUSPENDED") {
    return {
      title: `Revoke access for ${name}?`,
      body: "They are signed out right away and can't sign in again until access is restored. Their records stay as they are.",
      confirm: "Revoke access",
      destructive: true,
    };
  }
  if (ask.kind === "status") {
    return {
      title: `Restore access for ${name}?`,
      body: `They can sign in again as ${ROLE_LABEL[ask.account.role]}.`,
      confirm: "Restore access",
    };
  }
  if (ask.kind === "grant") {
    return {
      title: `Give ${name} staff access?`,
      body: "Choose a role. HR can manage employees, projects and files. Admin can also manage accounts, the Trash, backups and the audit trail.",
      confirm: "Give access",
    };
  }
  return {
    title: `Make ${name} ${ROLE_LABEL[ask.role]}?`,
    body:
      ask.role === "ADMIN"
        ? "Admins can also manage accounts, the Trash, backups and the audit trail."
        : "They lose access to accounts, the Trash, backups and the audit trail.",
    confirm: "Change role",
  };
}

function AccountsTab() {
  const { data, isPending, isError, error, refetch } = useAccounts();
  const changeRole = useChangeAccountRole();
  const changeStatus = useChangeAccountStatus();
  const [filter, setFilter] = useState("staff");
  const [q, setQ] = useState("");
  const [ask, setAsk] = useState(null);

  const all = data ?? [];
  const typed = q.trim().toLowerCase();
  const inFilter = all.filter(FILTERS.find((f) => f.value === filter).match);
  const shown = typed
    ? inFilter.filter((a) =>
        [displayName(a), a.username, a.email].some((s) => s?.toLowerCase().includes(typed)))
    : inFilter;

  const busy = changeRole.isPending || changeStatus.isPending;
  const text = ask ? confirmText(ask) : null;

  const confirm = async () => {
    try {
      if (ask.kind === "status") await changeStatus.mutateAsync({ id: ask.account.id, status: ask.status });
      else await changeRole.mutateAsync({ id: ask.account.id, role: ask.role });
    } catch {
      // the toast shows why
    }
    setAsk(null);
  };

  return (
    <>
      <SettingsSection
        icon={UserCog}
        title="Accounts"
        description="Who can sign in to this system. New sign-ups wait here until you give them staff access. You can also switch between HR and Admin, or revoke access. You can't change your own account."
        bodyClassName=""
      >
        <div className="flex flex-wrap items-center gap-3 border-b border-zinc-200 p-4 dark:border-zinc-800">
          <div role="tablist" aria-label="Show" className="flex gap-1.5">
            {FILTERS.map((f) => {
              const count = all.filter(f.match).length;
              const selected = filter === f.value;
              return (
                <button
                  key={f.value}
                  type="button"
                  role="tab"
                  aria-selected={selected}
                  onClick={() => setFilter(f.value)}
                  className={`cursor-pointer rounded-full px-3 py-1.5 text-sm transition ${
                    selected
                      ? "bg-zinc-900 text-white dark:bg-zinc-100 dark:text-zinc-900"
                      : "text-zinc-600 hover:bg-zinc-100 dark:text-zinc-400 dark:hover:bg-zinc-800"
                  }`}
                >
                  {f.label} <span className="opacity-70">{count}</span>
                </button>
              );
            })}
          </div>
          <label className="relative ml-auto min-w-56 flex-1 sm:max-w-xs">
            <span className="sr-only">Search accounts</span>
            <Search className="pointer-events-none absolute left-3 top-1/2 size-4 -translate-y-1/2 text-muted-foreground" />
            <Input
              value={q}
              onChange={(e) => setQ(e.target.value)}
              placeholder="Search name, username or email"
              className="h-9 pl-9"
            />
          </label>
        </div>

        {isPending ? (
          <ListSkeleton label="Loading accounts…" rows={5} action rowClassName="px-5 py-3" />
        ) : isError ? (
          <div className="space-y-3 px-5 py-8">
            <p className="text-sm text-destructive">{errorMessage(error)}</p>
            <Button variant="outline" onClick={() => refetch()}>Try again</Button>
          </div>
        ) : shown.length === 0 ? (
          <p className="px-5 py-8 text-center text-sm text-muted-foreground">
            {typed
              ? "No account matches your search."
              : filter === "staff"
                ? "No staff accounts yet."
                : "No sign-ups. Accounts created on the sign-up page wait here for approval."}
          </p>
        ) : (
          <ul className="divide-y divide-zinc-100 dark:divide-zinc-800">
            {shown.map((a) => (
              <AccountRow key={a.id} account={a} onAsk={setAsk} />
            ))}
          </ul>
        )}
      </SettingsSection>

      <Dialog open={!!ask} onOpenChange={(open) => !open && !busy && setAsk(null)}>
        <DialogContent showCloseButton={false}>
          {text && (
            <>
              <DialogHeader>
                <DialogTitle>{text.title}</DialogTitle>
                <DialogDescription>{text.body}</DialogDescription>
              </DialogHeader>
              {ask.kind === "grant" && (
                <label className="flex items-center gap-3 text-sm">
                  Role
                  <select
                    value={ask.role}
                    onChange={(e) => setAsk({ ...ask, role: e.target.value })}
                    className={selectClass}
                  >
                    {STAFF_ROLES.map((r) => (
                      <option key={r} value={r}>{ROLE_LABEL[r]}</option>
                    ))}
                  </select>
                </label>
              )}
              <DialogFooter>
                <Button variant="outline" size="lg" onClick={() => setAsk(null)} disabled={busy}>
                  Cancel
                </Button>
                <Button
                  variant={text.destructive ? "destructive" : "default"}
                  size="lg"
                  onClick={confirm}
                  disabled={busy}
                >
                  {busy ? "Saving…" : text.confirm}
                </Button>
              </DialogFooter>
            </>
          )}
        </DialogContent>
      </Dialog>
    </>
  );
}

export default AccountsTab;

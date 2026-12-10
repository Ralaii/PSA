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
import {
  useAccounts,
  useChangeAccountRole,
  useChangeAccountStatus,
  useRejectAccount,
  useTransferSuperAdmin,
} from "@/hooks/useAccounts";
import { useMe } from "@/hooks/useMe";
import { ROLE, ROLE_LABEL, STAFF_ROLES } from "@/config/constant/role";
import { InviteButton, InviteDialog, OpenInvitations } from "./AccountInvites";
import { errorMessage } from "@/utils/apiError";
import { SettingsSection } from "./SettingsUi";

// roles the signed-in person can hand out: only the Super Admin gives the Admin role
const assignableRoles = (meSuper) => (meSuper ? [ROLE.HR, ROLE.ADMIN] : [ROLE.HR]);
// the Super Admin is untouchable; only the Super Admin changes Admins
const canManage = (a, meSuper) => a.role !== ROLE.SUPERADMIN && (a.role !== ROLE.ADMIN || meSuper);
const SUPERADMIN_BADGE = "bg-violet-50 text-violet-700 dark:bg-violet-950/50 dark:text-violet-300";
const STATUS = {
  ACTIVE: { label: "Active", cls: "bg-emerald-50 text-emerald-700 dark:bg-emerald-950/50 dark:text-emerald-300" },
  SUSPENDED: { label: "Disabled", cls: "bg-red-50 text-red-700 dark:bg-red-950/50 dark:text-red-300" },
  INACTIVE: { label: "Inactive", cls: "bg-zinc-100 text-zinc-600 dark:bg-zinc-800 dark:text-zinc-300" },
  PENDING: { label: "Awaiting approval", cls: "bg-amber-50 text-amber-700 dark:bg-amber-950/50 dark:text-amber-300" },
};

const isStaff = (a) => STAFF_ROLES.includes(a.role);
const isInactive = (a) => a.status === "SUSPENDED" || a.status === "INACTIVE";
// a sign-up that was never approved; it is activated by giving it a staff role
const isSignUp = (a) => a.role === "APPLICANT";

const FILTERS = [
  { value: "staff", label: "Staff", match: (a) => isStaff(a) && !isInactive(a) },
  { value: "signups", label: "Sign-ups", match: (a) => !isStaff(a) && !isInactive(a) },
  { value: "inactive", label: "Inactive", match: isInactive },
];

const EMPTY = {
  staff: "No active staff accounts.",
  signups: "No sign-ups. Accounts created on the sign-up page wait here for you to approve, disable or reject.",
  inactive: "No disabled accounts. Accounts you disable show up here, where you can enable them again.",
};

const fullName = (a) => [a.firstName, a.lastName].filter((s) => s && s !== "-").join(" ");
const displayName = (a) => fullName(a) || a.username;

const formatDay = (iso) =>
  iso ? new Date(iso).toLocaleDateString("en-US", { month: "short", day: "numeric", year: "numeric" }) : "—";

const selectClass =
  "h-9 cursor-pointer rounded-lg border border-zinc-300 bg-white px-2 text-sm text-zinc-900 outline-none " +
  "focus:border-zinc-900 focus:ring-2 focus:ring-zinc-900/20 disabled:cursor-not-allowed disabled:opacity-60 " +
  "dark:border-zinc-700 dark:bg-zinc-800 dark:text-zinc-100";

const dangerClass = "text-red-600 hover:text-red-700 dark:text-red-400";

function AccountRow({ account: a, onAsk, meSuper }) {
  const staff = isStaff(a);
  const manageable = canManage(a, meSuper);
  const inactive = isInactive(a);
  const pending = a.status === "PENDING";
  const status = STATUS[a.status] ?? { label: a.status, cls: STATUS.INACTIVE.cls };
  const selfNote = a.self
    ? "You can't change your own account"
    : a.role === ROLE.SUPERADMIN
      ? "Nobody can change the Super Admin's account"
      : !manageable
        ? "Only the Super Admin can change Admin accounts"
        : undefined;

  return (
    <li className="flex flex-wrap items-center gap-x-4 gap-y-2 px-5 py-3">
      <div className="min-w-48 flex-1">
        <p className="truncate font-medium text-zinc-900 dark:text-zinc-100">
          {displayName(a)}
          {a.self && <span className="ml-2 text-xs font-normal text-muted-foreground">(you)</span>}
        </p>
        <p className="truncate text-xs text-muted-foreground">
          {[a.username, a.email].filter(Boolean).join(" · ")} · since {formatDay(a.createdAt)}
          {a.email && !a.emailVerified && (
            <span
              title="This person hasn't opened the confirmation link sent to this address, so it may not be theirs. Password reset links aren't sent to unconfirmed emails."
              className="ml-2 rounded bg-amber-50 px-1.5 py-0.5 text-[11px] font-medium text-amber-700 dark:bg-amber-950/50 dark:text-amber-300"
            >
              Email not confirmed
            </span>
          )}
        </p>
      </div>

      {a.role === ROLE.SUPERADMIN ? (
        <Badge cls={SUPERADMIN_BADGE}>Super Admin</Badge>
      ) : staff && manageable && meSuper ? (
        <select
          aria-label={`Role of ${displayName(a)}`}
          title={selfNote}
          value={a.role}
          disabled={a.self}
          onChange={(e) => onAsk({ kind: "role", account: a, role: e.target.value })}
          className={selectClass}
        >
          {assignableRoles(true).map((r) => (
            <option key={r} value={r}>{ROLE_LABEL[r]}</option>
          ))}
        </select>
      ) : (
        <span className="text-sm text-muted-foreground">{ROLE_LABEL[a.role] ?? a.role}</span>
      )}

      <span className="w-32">
        <Badge cls={status.cls}>{status.label}</Badge>
      </span>

      <div className="flex min-w-56 flex-wrap justify-end gap-2">
        {staff && (!manageable || a.self) ? (
          <span className="text-xs text-muted-foreground" title={selfNote}>
            {a.self ? "You" : a.role === ROLE.SUPERADMIN ? "Can't be changed" : "Super Admin only"}
          </span>
        ) : inactive ? (
          <>
            {isSignUp(a) && (
              <Button variant="outline" onClick={() => onAsk({ kind: "reject", account: a })} className={dangerClass}>
                Delete
              </Button>
            )}
            <Button
              variant="outline"
              onClick={() => onAsk({ kind: "status", account: a, status: isSignUp(a) ? "PENDING" : "ACTIVE" })}
            >
              Enable
            </Button>
          </>
        ) : !staff && pending ? (
          <>
            <Button variant="outline" onClick={() => onAsk({ kind: "reject", account: a })} className={dangerClass}>
              Reject
            </Button>
            <Button variant="outline" onClick={() => onAsk({ kind: "status", account: a, status: "SUSPENDED" })}>
              Disable
            </Button>
            <Button variant="outline" onClick={() => onAsk({ kind: "grant", account: a, role: "HR" })}>
              Approve
            </Button>
          </>
        ) : !staff ? (
          <>
            <Button variant="outline" onClick={() => onAsk({ kind: "status", account: a, status: "SUSPENDED" })} className={dangerClass}>
              Disable
            </Button>
            <Button variant="outline" onClick={() => onAsk({ kind: "grant", account: a, role: "HR" })}>
              Give staff access
            </Button>
          </>
        ) : (
          <>
            {meSuper && a.role === ROLE.ADMIN && (
              <Button variant="outline" onClick={() => onAsk({ kind: "transfer", account: a })}>
                Make Super Admin
              </Button>
            )}
            <Button
              variant="outline"
              onClick={() => onAsk({ kind: "status", account: a, status: "SUSPENDED" })}
              className={dangerClass}
            >
              Disable
            </Button>
          </>
        )}
      </div>
    </li>
  );
}

function confirmText(ask) {
  const name = displayName(ask.account);
  if (ask.kind === "status" && ask.status === "SUSPENDED") {
    return {
      title: `Disable ${name}?`,
      body: isSignUp(ask.account)
        ? "Their sign-up moves to Inactive and they can't sign in. You can enable it again later (it goes back to awaiting approval) or delete it."
        : "They are signed out right away and can't sign in until you enable them again. Their records stay as they are, and you'll find them under Inactive.",
      confirm: "Disable",
      destructive: true,
    };
  }
  if (ask.kind === "status" && ask.status === "PENDING") {
    return {
      title: `Enable ${name}'s sign-up?`,
      body: "It goes back to Sign-ups, awaiting your approval. They still can't sign in until you approve it.",
      confirm: "Enable",
    };
  }
  if (ask.kind === "status") {
    return {
      title: `Enable ${name}?`,
      body: `They can sign in again as ${ROLE_LABEL[ask.account.role]}.`,
      confirm: "Enable",
    };
  }
  if (ask.kind === "transfer") {
    return {
      title: `Make ${name} the Super Admin?`,
      body: `There is only one Super Admin. You become a regular Admin: you can no longer manage Admins, and only ${name} can give the role back.`,
      confirm: "Hand over",
      destructive: true,
    };
  }
  if (ask.kind === "reject") {
    const disabled = isInactive(ask.account);
    return {
      title: disabled ? `Delete ${name}'s sign-up?` : `Reject ${name}'s sign-up?`,
      body: "Their account is deleted and they can't sign in. They can sign up again later.",
      confirm: disabled ? "Delete" : "Reject",
      destructive: true,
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
  const { data: me } = useMe();
  const meSuper = me?.role === ROLE.SUPERADMIN;
  const transfer = useTransferSuperAdmin();
  const changeRole = useChangeAccountRole();
  const changeStatus = useChangeAccountStatus();
  const reject = useRejectAccount();
  const [inviting, setInviting] = useState(false);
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

  const busy = changeRole.isPending || changeStatus.isPending || reject.isPending || transfer.isPending;
  const text = ask ? confirmText(ask) : null;

  const confirm = async () => {
    try {
      if (ask.kind === "transfer") await transfer.mutateAsync(ask.account.id);
      else if (ask.kind === "reject") await reject.mutateAsync(ask.account.id);
      else if (ask.kind === "status") await changeStatus.mutateAsync({ id: ask.account.id, status: ask.status });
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
        description={
          meSuper
            ? "Who can sign in to this system. As Super Admin you manage HR and Admins: invite, approve, switch roles, disable, or hand your role to another Admin. Disabled accounts are under Inactive."
            : "Who can sign in to this system. Invite HR staff, approve or reject sign-ups, and disable or enable HR accounts. Only the Super Admin can change Admins. Disabled accounts are under Inactive."
        }
        action={<InviteButton onClick={() => setInviting(true)} />}
        bodyClassName=""
      >
        <OpenInvitations />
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
                      ? "bg-psa-navy text-white dark:bg-zinc-100 dark:text-zinc-900"
                      : "text-zinc-600 hover:bg-hover dark:text-zinc-400 dark:hover:bg-zinc-800"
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
          <ListSkeleton label="Loading accounts…" rows={5} rowClassName="gap-x-4 px-5 py-3"
            trailing={["h-8 w-24 rounded-md", "mr-16 h-5 w-16 rounded-full", "h-8 w-40 rounded-md"]} />
        ) : isError ? (
          <div className="space-y-3 px-5 py-8">
            <p className="text-sm text-destructive">{errorMessage(error)}</p>
            <Button variant="outline" onClick={() => refetch()}>Try again</Button>
          </div>
        ) : shown.length === 0 ? (
          <p className="px-5 py-8 text-center text-sm text-muted-foreground">
            {typed ? "No account matches your search." : EMPTY[filter]}
          </p>
        ) : (
          <ul className="divide-y divide-zinc-100 dark:divide-zinc-800">
            {shown.map((a) => (
              <AccountRow key={a.id} account={a} onAsk={setAsk} meSuper={meSuper} />
            ))}
          </ul>
        )}
      </SettingsSection>

      <InviteDialog open={inviting} onClose={() => setInviting(false)} canInviteAdmin={meSuper} />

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
                    {assignableRoles(meSuper).map((r) => (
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

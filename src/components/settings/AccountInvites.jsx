import { useState } from "react";
import { Check, Copy, MailPlus } from "lucide-react";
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
import { useCreateInvitation, useOpenInvitations, useRevokeInvitation } from "@/hooks/useAccounts";
import { errorMessage } from "@/utils/apiError";

const ROLE_LABEL = { HR: "HR", ADMIN: "Admin" };

const formatDateTime = (iso) =>
  iso
    ? new Date(iso).toLocaleString("en-US", {
        month: "short", day: "numeric", year: "numeric", hour: "numeric", minute: "2-digit",
      })
    : "—";

const selectClass =
  "h-9 cursor-pointer rounded-lg border border-zinc-300 bg-white px-2 text-sm text-zinc-900 outline-none " +
  "focus:border-zinc-900 focus:ring-2 focus:ring-zinc-900/20 dark:border-zinc-700 dark:bg-zinc-800 dark:text-zinc-100";

/** The "Invite" button for the Accounts header. */
export function InviteButton({ onClick }) {
  return (
    <Button onClick={onClick}>
      <MailPlus className="size-4" /> Invite
    </Button>
  );
}

/** Create an invitation, then show its one-time link. */
export function InviteDialog({ open, onClose, canInviteAdmin = false }) {
  const create = useCreateInvitation();
  const [email, setEmail] = useState("");
  const [role, setRole] = useState("HR");
  const [created, setCreated] = useState(null);
  const [copied, setCopied] = useState(false);

  const close = () => {
    if (create.isPending) return;
    setEmail("");
    setRole("HR");
    setCreated(null);
    setCopied(false);
    onClose();
  };

  const submit = async (e) => {
    e.preventDefault();
    try {
      setCreated(await create.mutateAsync({ email: email.trim(), role }));
    } catch {
      // the toast shows why
    }
  };

  const copy = async () => {
    try {
      await navigator.clipboard.writeText(created.link);
      setCopied(true);
    } catch {
      setCopied(false);
    }
  };

  return (
    <Dialog open={open} onOpenChange={(o) => !o && close()}>
      <DialogContent>
        {!created ? (
          <form onSubmit={submit} className="space-y-4">
            <DialogHeader>
              <DialogTitle>Invite someone</DialogTitle>
              <DialogDescription>
                They get a link to choose their own username and password. The account is active as soon as
                they finish. The link works once and expires after 7 days.
              </DialogDescription>
            </DialogHeader>
            <label className="block space-y-1.5 text-sm">
              <span className="font-medium">Email</span>
              <Input
                type="email"
                required
                autoFocus
                value={email}
                onChange={(e) => setEmail(e.target.value)}
                placeholder="name@example.com"
              />
            </label>
            <label className="flex items-center gap-3 text-sm">
              <span className="font-medium">Role</span>
              <select value={role} onChange={(e) => setRole(e.target.value)} className={selectClass}>
                <option value="HR">HR</option>
                {canInviteAdmin && <option value="ADMIN">Admin</option>}
              </select>
            </label>
            <DialogFooter>
              <Button type="button" variant="outline" size="lg" onClick={close} disabled={create.isPending}>
                Cancel
              </Button>
              <Button type="submit" size="lg" disabled={create.isPending || !email.trim()}>
                {create.isPending ? "Creating…" : "Create invitation"}
              </Button>
            </DialogFooter>
          </form>
        ) : (
          <div className="space-y-4">
            <DialogHeader>
              <DialogTitle>Invitation ready</DialogTitle>
              <DialogDescription>
                {created.emailed
                  ? `We emailed this link to ${created.email}. You can also copy it below.`
                  : created.mailConfigured
                    ? `Sending the email failed (the server log says why), so nothing was sent. Copy the link and send it to ${created.email} yourself.`
                    : `Email isn't set up, so nothing was sent. Copy the link and send it to ${created.email} yourself.`}{" "}
                This is the only time the link is shown.
              </DialogDescription>
            </DialogHeader>
            <div className="flex items-center gap-2">
              <Input readOnly value={created.link} onFocus={(e) => e.target.select()} className="font-mono text-xs" />
              <Button type="button" variant="outline" onClick={copy} aria-label="Copy link">
                {copied ? <Check className="size-4" /> : <Copy className="size-4" />}
                {copied ? "Copied" : "Copy"}
              </Button>
            </div>
            <p className="text-xs text-muted-foreground">
              For {created.email} as {ROLE_LABEL[created.role]} · expires {formatDateTime(created.expiresAt)}
            </p>
            <DialogFooter>
              <Button size="lg" onClick={close}>Done</Button>
            </DialogFooter>
          </div>
        )}
      </DialogContent>
    </Dialog>
  );
}

/** Open invitations, each with Revoke. Renders nothing when there are none. */
export function OpenInvitations() {
  const { data, isError, error } = useOpenInvitations();
  const revoke = useRevokeInvitation();
  const [asking, setAsking] = useState(null);

  if (isError) {
    return <p className="border-b border-zinc-200 px-5 py-3 text-sm text-destructive dark:border-zinc-800">{errorMessage(error)}</p>;
  }
  if (!data?.length) return null;

  const confirm = async () => {
    try {
      await revoke.mutateAsync(asking.id);
    } catch {
      // the toast shows why
    }
    setAsking(null);
  };

  return (
    <div className="border-b border-zinc-200 bg-zinc-50/60 dark:border-zinc-800 dark:bg-zinc-900/40">
      <p className="px-5 pt-3 text-xs font-medium uppercase tracking-wide text-muted-foreground">
        Open invitations
      </p>
      <ul className="divide-y divide-zinc-100 dark:divide-zinc-800">
        {data.map((inv) => (
          <li key={inv.id} className="flex flex-wrap items-center gap-x-4 gap-y-1 px-5 py-2.5">
            <div className="min-w-48 flex-1">
              <p className="truncate text-sm font-medium text-zinc-900 dark:text-zinc-100">{inv.email}</p>
              <p className="text-xs text-muted-foreground">
                {ROLE_LABEL[inv.role] ?? inv.role} · expires {formatDateTime(inv.expiresAt)}
              </p>
            </div>
            <Button
              variant="outline"
              onClick={() => setAsking(inv)}
              className="text-red-600 hover:text-red-700 dark:text-red-400"
            >
              Revoke
            </Button>
          </li>
        ))}
      </ul>

      <Dialog open={!!asking} onOpenChange={(o) => !o && !revoke.isPending && setAsking(null)}>
        <DialogContent showCloseButton={false}>
          <DialogHeader>
            <DialogTitle>Revoke the invitation for {asking?.email}?</DialogTitle>
            <DialogDescription>The link stops working right away. You can invite them again later.</DialogDescription>
          </DialogHeader>
          <DialogFooter>
            <Button variant="outline" size="lg" onClick={() => setAsking(null)} disabled={revoke.isPending}>
              Cancel
            </Button>
            <Button variant="destructive" size="lg" onClick={confirm} disabled={revoke.isPending}>
              {revoke.isPending ? "Revoking…" : "Revoke"}
            </Button>
          </DialogFooter>
        </DialogContent>
      </Dialog>
    </div>
  );
}

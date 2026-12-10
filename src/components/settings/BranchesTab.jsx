import { useState } from "react";
import { Building2, Check, Pencil, Plus, Power, PowerOff, Trash2 } from "lucide-react";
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
import {
  useBranchMasterlist,
  useCreateBranch,
  useDeleteBranch,
  useSetBranchActive,
  useUpdateBranch,
} from "@/hooks/useBranch";
import { errorMessage } from "@/utils/apiError";
import { SettingsSection } from "./SettingsUi";
import { ListSkeleton } from "@/components/skeleton/shared/ListSkeleton";

// Same rule as the backend: case and extra spaces don't make a different branch.
const clean = (s) => (s ?? "").trim().replace(/\s+/g, " ");
const key = (s) => clean(s).toLowerCase();

const plural = (n, word) => `${n} ${word}${n === 1 ? "" : "s"}`;

function usageText(b) {
  const parts = [];
  if (b.employees) parts.push(plural(b.employees, "employee"));
  if (b.jobPostings) parts.push(plural(b.jobPostings, "job posting"));
  return parts.length ? parts.join(" · ") : "Not used yet";
}

const inUse = (b) => b.employees > 0 || b.jobPostings > 0;

const nameError = (name, all, selfId) => {
  if (!clean(name)) return "Name is required";
  if (all.some((b) => b.id !== selfId && key(b.name) === key(name))) return "Another branch already has this name";
  return null;
};

function AddBranchForm({ all }) {
  const create = useCreateBranch();
  const [name, setName] = useState("");
  const [location, setLocation] = useState("");
  const [touched, setTouched] = useState(false);

  const error = nameError(name, all);

  const onSubmit = async (e) => {
    e.preventDefault();
    setTouched(true);
    if (error) return;
    try {
      await create.mutateAsync({ name: clean(name), location: clean(location) || null });
      setName(""); setLocation(""); setTouched(false);
    } catch {
      // the toast shows why
    }
  };

  return (
    <form onSubmit={onSubmit} noValidate className="flex flex-wrap items-start gap-3 border-b border-zinc-200 p-4 dark:border-zinc-800">
      <div className="min-w-48 flex-1">
        <Input
          aria-label="Branch name"
          aria-invalid={(touched && !!error) || undefined}
          placeholder="Branch name, e.g. NCR Provincial Statistical Office III"
          value={name}
          onChange={(e) => setName(e.target.value)}
          className="h-10"
          disabled={create.isPending}
        />
        {touched && error && <p className="mt-1 text-xs text-destructive">{error}</p>}
      </div>
      <Input
        aria-label="Location (optional)"
        placeholder="Location (optional)"
        value={location}
        onChange={(e) => setLocation(e.target.value)}
        className="h-10 min-w-48 flex-1"
        disabled={create.isPending}
      />
      <Button type="submit" size="lg" className="h-10" disabled={create.isPending}>
        <Plus className="size-4" /> {create.isPending ? "Adding…" : "Add branch"}
      </Button>
    </form>
  );
}

function BranchRow({ branch, all, onDelete }) {
  const update = useUpdateBranch();
  const setActive = useSetBranchActive();
  const [editing, setEditing] = useState(false);
  const [name, setName] = useState(branch.name);
  const [location, setLocation] = useState(branch.location ?? "");

  const error = nameError(name, all, branch.id);
  const unchanged = clean(name) === branch.name && clean(location) === (branch.location ?? "");

  const start = () => { setName(branch.name); setLocation(branch.location ?? ""); setEditing(true); };
  const cancel = () => setEditing(false);
  const save = async () => {
    if (error) return;
    if (unchanged) return cancel();
    try {
      await update.mutateAsync({ id: branch.id, name: clean(name), location: clean(location) || null });
      setEditing(false);
    } catch {
      // the toast shows why; keep the editor open
    }
  };
  const keys = (e) => {
    if (e.key === "Enter") { e.preventDefault(); save(); }
    if (e.key === "Escape") cancel();
  };

  if (editing) {
    return (
      <li className="flex flex-wrap items-start gap-2 px-5 py-3">
        <div className="min-w-48 flex-1">
          <Input
            autoFocus
            aria-label={`New name for ${branch.name}`}
            aria-invalid={!!error || undefined}
            value={name}
            onChange={(e) => setName(e.target.value)}
            onKeyDown={keys}
            className="h-9"
            disabled={update.isPending}
          />
          <p className={`mt-1 text-xs ${error ? "text-destructive" : "text-muted-foreground"}`}>
            {error ?? (branch.employees
              ? `${plural(branch.employees, "employee")} will show the new name.`
              : "Press Enter to save, Esc to cancel.")}
          </p>
        </div>
        <Input
          aria-label={`Location of ${branch.name} (optional)`}
          placeholder="Location (optional)"
          value={location}
          onChange={(e) => setLocation(e.target.value)}
          onKeyDown={keys}
          className="h-9 min-w-48 flex-1"
          disabled={update.isPending}
        />
        <Button size="lg" onClick={save} disabled={!!error || update.isPending}>
          <Check className="size-4" /> {update.isPending ? "Saving…" : "Save"}
        </Button>
        <Button size="lg" variant="ghost" onClick={cancel} disabled={update.isPending}>
          Cancel
        </Button>
      </li>
    );
  }

  const used = inUse(branch);
  return (
    <li className={`flex items-center gap-3 px-5 py-3 ${branch.active ? "" : "bg-zinc-50 dark:bg-zinc-900/60"}`}>
      <div className="min-w-0 flex-1">
        <p className="flex items-center gap-2">
          <span className={`truncate font-medium ${branch.active ? "text-zinc-900 dark:text-zinc-100" : "text-zinc-500"}`}>
            {branch.name}
          </span>
          {!branch.active && (
            <span className="shrink-0 rounded-full bg-zinc-200 px-2 py-0.5 text-[11px] font-medium text-zinc-600 dark:bg-zinc-800 dark:text-zinc-400">
              Inactive
            </span>
          )}
        </p>
        <p className="truncate text-xs text-muted-foreground">
          {branch.location ? `${branch.location} · ` : ""}{usageText(branch)}
        </p>
      </div>
      <Button variant="ghost" size="icon" aria-label={`Edit ${branch.name}`} title="Edit" onClick={start}>
        <Pencil className="size-4" />
      </Button>
      <Button
        variant="ghost"
        size="icon"
        aria-label={`${branch.active ? "Deactivate" : "Reactivate"} ${branch.name}`}
        title={branch.active
          ? "Deactivate: hide it from branch dropdowns. Employees already on it keep it."
          : "Reactivate: show it in branch dropdowns again"}
        disabled={setActive.isPending}
        onClick={() => setActive.mutate({ id: branch.id, active: !branch.active })}
      >
        {branch.active ? <PowerOff className="size-4" /> : <Power className="size-4" />}
      </Button>
      <Button
        variant="ghost"
        size="icon"
        aria-label={`Delete ${branch.name}`}
        title={used ? "In use, so it can't be deleted. Deactivate it instead." : "Delete"}
        disabled={used}
        onClick={() => onDelete(branch)}
        className="text-zinc-500 hover:text-destructive"
      >
        <Trash2 className="size-4" />
      </Button>
    </li>
  );
}

function BranchesTab() {
  const { data, isPending, isError, error, refetch } = useBranchMasterlist();
  const remove = useDeleteBranch();
  const [toDelete, setToDelete] = useState(null);

  const all = data ?? [];
  const activeCount = all.filter((b) => b.active).length;

  const confirmDelete = async () => {
    try {
      await remove.mutateAsync(toDelete.id);
    } catch {
      // the toast shows why
    }
    setToDelete(null);
  };

  return (
    <>
      <SettingsSection
        icon={Building2}
        title="Branches"
        description="The offices employees and job postings belong to. Deactivate a branch to hide it from dropdowns; employees already on it keep it. Only unused branches can be deleted."
        bodyClassName=""
      >
        <AddBranchForm all={all} />

        {isPending ? (
          <ListSkeleton label="Loading branches…" rows={4} action={2} rowClassName="px-5 py-3" />
        ) : isError ? (
          <div className="space-y-3 px-5 py-8">
            <p className="text-sm text-destructive">{errorMessage(error)}</p>
            <Button variant="outline" onClick={() => refetch()}>Try again</Button>
          </div>
        ) : all.length === 0 ? (
          <p className="px-5 py-8 text-center text-sm text-muted-foreground">
            No branches yet. Add the first one above; employees can&apos;t be assigned a branch until there is one.
          </p>
        ) : (
          <ul className="divide-y divide-zinc-100 dark:divide-zinc-800">
            {all.map((b) => (
              <BranchRow key={b.id} branch={b} all={all} onDelete={setToDelete} />
            ))}
          </ul>
        )}

        {all.length > 0 && (
          <p className="border-t border-zinc-200 px-5 py-2.5 text-xs text-muted-foreground dark:border-zinc-800">
            {all.length} {all.length === 1 ? "branch" : "branches"}
            {activeCount !== all.length && ` · ${activeCount} active`}
          </p>
        )}
      </SettingsSection>

      <Dialog open={!!toDelete} onOpenChange={(open) => !open && !remove.isPending && setToDelete(null)}>
        <DialogContent showCloseButton={false}>
          <DialogHeader>
            <DialogTitle>Delete “{toDelete?.name}”?</DialogTitle>
            <DialogDescription>
              No employee or job posting uses it. It will be removed from the list; you can add it again later.
            </DialogDescription>
          </DialogHeader>
          <DialogFooter>
            <Button variant="outline" size="lg" onClick={() => setToDelete(null)} disabled={remove.isPending}>
              Cancel
            </Button>
            <Button variant="destructive" size="lg" onClick={confirmDelete} disabled={remove.isPending}>
              {remove.isPending ? "Deleting…" : "Delete"}
            </Button>
          </DialogFooter>
        </DialogContent>
      </Dialog>
    </>
  );
}

export default BranchesTab;

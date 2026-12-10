import { useState } from "react";
import { Briefcase, Check, Pencil, Plus, Search, Trash2, X } from "lucide-react";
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
  useCreatePosition,
  useDeletePosition,
  usePositionMasterlist,
  useRenamePosition,
} from "@/hooks/usePosition";
import { errorMessage } from "@/utils/apiError";
import { SettingsSection } from "./SettingsUi";
import { ListSkeleton } from "@/components/skeleton/shared/ListSkeleton";

// Same rule as the backend: case and extra spaces don't make a different position.
const clean = (s) => s.trim().replace(/\s+/g, " ");
const key = (s) => clean(s).toLowerCase();

const plural = (n, word) => `${n} ${word}${n === 1 ? "" : "s"}`;

function usageText(p) {
  const parts = [];
  if (p.employees) parts.push(plural(p.employees, "employee"));
  if (p.contracts) parts.push(plural(p.contracts, "contract"));
  if (p.jobPostings) parts.push(plural(p.jobPostings, "job posting"));
  return parts.length ? parts.join(" · ") : "Not used yet";
}

const inUse = (p) => p.employees > 0 || p.contracts > 0 || p.jobPostings > 0;

function PositionRow({ position, all, onDelete }) {
  const rename = useRenamePosition();
  const [editing, setEditing] = useState(false);
  const [draft, setDraft] = useState(position.name);

  const trimmed = clean(draft);
  const taken = all.some((p) => p.id !== position.id && key(p.name) === key(draft));
  const error = !trimmed ? "Name is required" : taken ? "Another position already has this name" : null;
  const unchanged = trimmed === position.name;

  const start = () => { setDraft(position.name); setEditing(true); };
  const cancel = () => setEditing(false);
  const save = async () => {
    if (error) return;
    if (unchanged) return cancel();
    try {
      await rename.mutateAsync({ id: position.id, name: trimmed });
      setEditing(false);
    } catch {
      // the toast shows why; keep the editor open
    }
  };

  if (editing) {
    return (
      <li className="flex flex-wrap items-start gap-2 px-5 py-3">
        <div className="min-w-56 flex-1">
          <Input
            autoFocus
            aria-label={`New name for ${position.name}`}
            aria-invalid={!!error || undefined}
            value={draft}
            onChange={(e) => setDraft(e.target.value)}
            onKeyDown={(e) => {
              if (e.key === "Enter") { e.preventDefault(); save(); }
              if (e.key === "Escape") cancel();
            }}
            className="h-9"
            disabled={rename.isPending}
          />
          <p className={`mt-1 text-xs ${error ? "text-destructive" : "text-muted-foreground"}`}>
            {error ?? (position.employees
              ? `${plural(position.employees, "employee")} will show the new name.`
              : "Press Enter to save, Esc to cancel.")}
          </p>
        </div>
        <Button size="lg" onClick={save} disabled={!!error || rename.isPending}>
          <Check className="size-4" /> {rename.isPending ? "Saving…" : "Save"}
        </Button>
        <Button size="lg" variant="ghost" onClick={cancel} disabled={rename.isPending}>
          Cancel
        </Button>
      </li>
    );
  }

  const used = inUse(position);
  return (
    <li className="group flex items-center gap-3 px-5 py-3">
      <div className="min-w-0 flex-1">
        <p className="truncate font-medium text-zinc-900 dark:text-zinc-100">{position.name}</p>
        <p className="text-xs text-muted-foreground">{usageText(position)}</p>
      </div>
      <Button variant="ghost" size="icon" aria-label={`Rename ${position.name}`} title="Rename" onClick={start}>
        <Pencil className="size-4" />
      </Button>
      <Button
        variant="ghost"
        size="icon"
        aria-label={`Delete ${position.name}`}
        title={used ? "In use, so it can't be deleted. Rename it instead." : "Delete"}
        disabled={used}
        onClick={() => onDelete(position)}
        className="text-zinc-500 hover:text-destructive"
      >
        <Trash2 className="size-4" />
      </Button>
    </li>
  );
}

function PositionsTab() {
  const { data, isPending, isError, error, refetch } = usePositionMasterlist();
  const create = useCreatePosition();
  const remove = useDeletePosition();
  const [q, setQ] = useState("");
  const [toDelete, setToDelete] = useState(null);

  const all = data ?? [];
  const typed = key(q);
  const shown = typed ? all.filter((p) => p.name.toLowerCase().includes(typed)) : all;
  const canAdd = typed && !all.some((p) => key(p.name) === typed);

  const add = async () => {
    if (!canAdd) return;
    try {
      await create.mutateAsync(clean(q));
      setQ("");
    } catch {
      // the toast shows why
    }
  };

  const confirmDelete = async () => {
    try {
      await remove.mutateAsync(toDelete.id);
      setToDelete(null);
    } catch {
      setToDelete(null);
    }
  };

  return (
    <>
      <SettingsSection
        icon={Briefcase}
        title="Positions"
        description="The job titles employees, contracts and job postings use. Rename a position to fix a typo; everyone holding it shows the new name. Only unused positions can be deleted."
        bodyClassName=""
      >
        <form
          className="flex flex-wrap items-center gap-3 border-b border-zinc-200 p-4 dark:border-zinc-800"
          onSubmit={(e) => { e.preventDefault(); add(); }}
        >
          <label className="relative min-w-56 flex-1">
            <span className="sr-only">Search or add a position</span>
            <Search className="pointer-events-none absolute left-3 top-1/2 size-4 -translate-y-1/2 text-muted-foreground" />
            <Input
              value={q}
              onChange={(e) => setQ(e.target.value)}
              placeholder="Search or add a position"
              className="h-10 pl-9 pr-9"
              disabled={create.isPending}
            />
            {q && (
              <button
                type="button"
                aria-label="Clear search"
                onClick={() => setQ("")}
                className="absolute right-2 top-1/2 -translate-y-1/2 rounded p-1 text-muted-foreground hover:bg-hover dark:hover:bg-zinc-800"
              >
                <X className="size-4" />
              </button>
            )}
          </label>
          <Button type="submit" size="lg" className="h-10" disabled={!canAdd || create.isPending}>
            <Plus className="size-4" />
            {create.isPending ? "Adding…" : canAdd ? `Add “${clean(q)}”` : "Add position"}
          </Button>
        </form>

        {isPending ? (
          <ListSkeleton label="Loading positions…" rows={6} action={2} rowClassName="px-5 py-3" />
        ) : isError ? (
          <div className="space-y-3 px-5 py-8">
            <p className="text-sm text-destructive">{errorMessage(error)}</p>
            <Button variant="outline" onClick={() => refetch()}>Try again</Button>
          </div>
        ) : shown.length === 0 ? (
          <p className="px-5 py-8 text-center text-sm text-muted-foreground">
            {typed ? `No position matches “${clean(q)}”. Use Add to create it.` : "No positions yet. Type a name above to add the first one."}
          </p>
        ) : (
          <ul className="divide-y divide-zinc-100 dark:divide-zinc-800">
            {shown.map((p) => (
              <PositionRow key={p.id} position={p} all={all} onDelete={setToDelete} />
            ))}
          </ul>
        )}

        {all.length > 0 && (
          <p className="border-t border-zinc-200 px-5 py-2.5 text-xs text-muted-foreground dark:border-zinc-800">
            {typed ? `${shown.length} of ${all.length}` : plural(all.length, "position")}
          </p>
        )}
      </SettingsSection>

      <Dialog open={!!toDelete} onOpenChange={(open) => !open && !remove.isPending && setToDelete(null)}>
        <DialogContent showCloseButton={false}>
          <DialogHeader>
            <DialogTitle>Delete “{toDelete?.name}”?</DialogTitle>
            <DialogDescription>
              It isn&apos;t used by any employee, contract or job posting. It will be removed from the
              list; you can add it again later.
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

export default PositionsTab;

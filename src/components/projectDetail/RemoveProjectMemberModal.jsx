import { useId, useState } from "react";
import {
  Dialog,
  DialogContent,
  DialogDescription,
  DialogHeader,
  DialogTitle,
} from "@/components/ui/dialog";
import { Label } from "@/components/ui/label";
import { Button } from "@/components/ui/button";
import EntityCombobox from "@/components/ui/EntityCombobox";
import { useEndProjectMember } from "@/hooks/useProject";
import { formatDate } from "@/utils/format";
import { todayISO } from "@/utils/project";

function RemoveProjectMemberModal({ projectId, members, onClose }) {
  const uid = useId();
  const end = useEndProjectMember(projectId);
  const [picked, setPicked] = useState(null);

  const today = todayISO();
  const endDate = picked && picked.startDate > today ? picked.startDate : today;

  const items = members.map((m) => ({
    id: m.assignmentId,
    title: m.name,
    sub: [m.projectEmployeeNum, m.projectPosition].filter(Boolean).join(" · "),
    search: [m.name, m.projectEmployeeNum, m.projectPosition].filter(Boolean).join(" "),
    startDate: m.startDate,
  }));
  const useMembers = () => ({ items, isPending: false });

  const handleSubmit = (e) => {
    e.preventDefault();
    if (!picked || end.isPending) return;
    end.mutate({ assignmentId: picked.id, endDate }, { onSuccess: onClose });
  };

  return (
    <Dialog open onOpenChange={(open) => !open && onClose()}>

      <DialogContent className="gap-0 p-6 sm:max-w-xl sm:p-8">
        <form onSubmit={handleSubmit} className="space-y-6">
          <DialogHeader className="space-y-1.5 pb-1">

            <DialogTitle>Remove Project Member</DialogTitle>
            <DialogDescription>
              They'll be taken off the active team as of today. Their past work stays on
              record, and you can still find them under Former members.
            </DialogDescription>

          </DialogHeader>

          <div className="space-y-2.5">
            <Label htmlFor={`${uid}-member`}>Member</Label>
            <EntityCombobox
              id={`${uid}-member`}
              picker={{
                placeholder: "Search member name or employee number...",
                useSearch: useMembers,
                local: true,
              }}
              value={picked}
              onChange={setPicked}
            />
          </div>

          {picked && (
            <div className="rounded-lg bg-muted px-4 py-3">
              <p className="text-xs text-muted-foreground">Selected Member</p>
              <p className="truncate text-sm font-semibold">{picked.title}</p>
              <p className="truncate text-xs text-muted-foreground">{picked.sub}</p>
              <p className="mt-2 text-xs text-muted-foreground">
                End date will be set to{" "}
                <span className="font-medium text-foreground">{formatDate(endDate)}</span>
              </p>
            </div>
          )}

          <Button
            type="submit"
            variant="destructive"
            disabled={!picked || end.isPending}
            className="mt-2 h-11 w-full cursor-pointer"
          >
            {end.isPending ? "Removing…" : "Remove Member"}
          </Button>
        </form>
      </DialogContent>
    </Dialog>
  );
}

export default RemoveProjectMemberModal;
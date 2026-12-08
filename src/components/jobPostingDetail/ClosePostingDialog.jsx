import {
  Dialog, DialogContent, DialogDescription, DialogHeader, DialogTitle,
} from "@/components/ui/dialog";
import { Button } from "@/components/ui/button";

function ClosePostingModal({ title, isPending, onConfirm, onClose }) {
  return (
    <Dialog open onOpenChange={(open) => !open && onClose()}>
      <DialogContent className="p-6 sm:max-w-md">
        <DialogHeader className="space-y-1.5">
          <DialogTitle>Close this posting?</DialogTitle>
          <DialogDescription>
            "{title}" will stop accepting new applications.
          </DialogDescription>
        </DialogHeader>
        <div className="mt-4 grid grid-cols-2 gap-3">
          <Button variant="outline" className="h-11 cursor-pointer" onClick={onClose} disabled={isPending}>
            Cancel
          </Button>
          <Button className="h-11 cursor-pointer" onClick={onConfirm} disabled={isPending}>
            {isPending ? "Closing…" : "Close posting"}
          </Button>
        </div>
      </DialogContent>
    </Dialog>
  );
}

export default ClosePostingModal;
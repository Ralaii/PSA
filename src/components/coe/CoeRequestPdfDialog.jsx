import { useEffect, useMemo } from "react";
import { useQuery } from "@tanstack/react-query";
import { Download, ExternalLink } from "lucide-react";
import { Button } from "@/components/ui/button";
import {
  Dialog,
  DialogContent,
  DialogDescription,
  DialogFooter,
  DialogHeader,
  DialogTitle,
} from "@/components/ui/dialog";
import { coeRequestService } from "@/services/hrService";
import { errorMessage } from "@/utils/apiError";
import { formatDate } from "@/lib/format";
import { DocumentSkeleton } from "@/components/skeleton/coe/DocumentSkeleton";

function download(url, fileName) {
  const a = document.createElement("a");
  a.href = url;
  a.download = fileName;
  a.click();
}

// Mounted only while open, so the object URL lives exactly as long as the dialog shows it.
function SavedCoe({ row }) {
  const { data: blob, isError, error } = useQuery({
    queryKey: ["coe-requests", "pdf", row.id],
    queryFn: () => coeRequestService.pdf(row.id),
    staleTime: Infinity, // the saved file never changes
    gcTime: 60_000,
  });
  const url = useMemo(() => (blob ? URL.createObjectURL(blob) : null), [blob]);
  useEffect(() => () => url && URL.revokeObjectURL(url), [url]);

  const fileName = `COE-${row.coeNumber}.pdf`;

  return (
    <>
      <div className="h-[70vh] overflow-hidden rounded-lg border border-zinc-200 bg-zinc-300 dark:border-zinc-800 dark:bg-muted">
        {url && <iframe src={url} title={`COE ${row.coeNumber}`} className="h-full w-full" />}
        {!url && !isError && <DocumentSkeleton label="Loading the saved COE…" />}
        {isError && (
          <p className="flex h-full items-center justify-center px-6 text-center text-sm text-red-500">
            {errorMessage(error)}
          </p>
        )}
      </div>

      <DialogFooter>
        <Button variant="outline" size="lg" disabled={!url} onClick={() => window.open(url, "_blank", "noopener")}>
          <ExternalLink className="size-4" /> Open in new tab
        </Button>
        <Button size="lg" disabled={!url} onClick={() => download(url, fileName)}>
          <Download className="size-4" /> Download
        </Button>
      </DialogFooter>
    </>
  );
}

/** The COE PDF exactly as it was when the request was logged. */
function CoeRequestPdfDialog({ row, open, onOpenChange }) {
  return (
    <Dialog open={open} onOpenChange={onOpenChange}>
      <DialogContent className="sm:max-w-4xl">
        <DialogHeader>
          <DialogTitle>COE {row?.coeNumber}</DialogTitle>
          <DialogDescription>
            {row?.employeeName ? `${row.employeeName} · ` : ""}
            Requested {formatDate(row?.requestedOn)} · saved as it was when the request was logged.
          </DialogDescription>
        </DialogHeader>
        {open && row && <SavedCoe row={row} />}
      </DialogContent>
    </Dialog>
  );
}

export default CoeRequestPdfDialog;

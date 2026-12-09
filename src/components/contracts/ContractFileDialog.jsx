import { useState } from "react";
import { Button } from "@/components/ui/button";
import {
  Dialog,
  DialogContent,
  DialogDescription,
  DialogFooter,
  DialogHeader,
  DialogTitle,
} from "@/components/ui/dialog";
import { useContractFile } from "@/hooks/useContracts";
import { formatDate } from "@/lib/format";
import { PdfPicker } from "./contractUi";
import { pdfProblem } from "./contractUtils";

function FileForm({ save, target, files, onCancel, onDone }) {
  const [file, setFile] = useState(null);
  const [documentId, setDocumentId] = useState("");
  const [tried, setTried] = useState(false);

  const problem = documentId ? null : pdfProblem(file);
  const show = (tried || !!file) && problem;

  const submit = async (e) => {
    e.preventDefault();
    setTried(true);
    if (problem) return;
    try {
      await save.mutateAsync({ contractId: target.id, file: documentId ? null : file, documentId });
      onDone();
    } catch {
      // the toast shows the server's message
    }
  };

  return (
    <>
      <form id="contract-file-form" onSubmit={submit} noValidate className="space-y-3">
        {!documentId && <PdfPicker file={file} onChange={setFile} invalid={!!show} />}
        {show && <p className="text-xs text-destructive">{problem}</p>}

        {files.length > 0 && !file && (
          <div>
            <p className="mb-2 text-xs text-muted-foreground">Or attach a file already on record</p>
            <ul className="divide-y divide-zinc-100 rounded-lg border border-zinc-200 dark:divide-zinc-800 dark:border-zinc-800">
              {files.map((f) => (
                <li key={f.id}>
                  <label className="flex cursor-pointer items-center gap-3 px-3 py-2 text-sm">
                    <input
                      type="radio"
                      name="existing"
                      checked={documentId === f.id}
                      onChange={() => setDocumentId(f.id)}
                      onClick={() => documentId === f.id && setDocumentId("")}
                    />
                    <span className="min-w-0 flex-1 truncate">{f.fileName}</span>
                    <span className="shrink-0 text-xs text-muted-foreground">{formatDate(f.uploadedAt)}</span>
                  </label>
                </li>
              ))}
            </ul>
          </div>
        )}
      </form>

      <DialogFooter>
        <Button type="button" variant="outline" size="lg" onClick={onCancel} disabled={save.isPending}>
          Cancel
        </Button>
        <Button type="submit" form="contract-file-form" size="lg" disabled={save.isPending || (tried && !!problem)}>
          {save.isPending ? "Saving…" : documentId ? "Attach" : "Upload"}
        </Button>
      </DialogFooter>
    </>
  );
}

/**
 * Upload (or replace) the scan of one contract or extension, or attach a contract PDF already
 * on the person's record. A replaced scan stays on record under "Other contract files".
 */
function ContractFileDialog({ open, onOpenChange, employeeId, target, files = [] }) {
  const save = useContractFile(employeeId);
  return (
    <Dialog open={open} onOpenChange={(o) => !save.isPending && onOpenChange(o)}>
      <DialogContent className="sm:max-w-lg">
        <DialogHeader>
          <DialogTitle>{target?.file ? "Replace scanned contract" : "Upload scanned contract"}</DialogTitle>
          <DialogDescription>
            {target?.parentId ? "Extension" : "Contract"} {formatDate(target?.startDate)} – {formatDate(target?.endDate) ?? "no end date"}
          </DialogDescription>
        </DialogHeader>

        {/* mounted on each open, so the choice starts empty every time */}
        <FileForm save={save} target={target} files={files} onCancel={() => onOpenChange(false)} onDone={() => onOpenChange(false)} />
      </DialogContent>
    </Dialog>
  );
}

export default ContractFileDialog;

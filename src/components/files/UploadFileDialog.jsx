import { useRef, useState } from "react";
import { FileText, UploadCloud, X } from "lucide-react";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { Label } from "@/components/ui/label";
import {
  Dialog,
  DialogContent,
  DialogDescription,
  DialogFooter,
  DialogHeader,
  DialogTitle,
} from "@/components/ui/dialog";
import EntityCombobox from "@/components/ui/EntityCombobox";
import { FormSelect } from "@/components/ui/FormSelect";
import { employeePicker } from "@/components/employee/employeePicker";
import { DOCUMENT_TYPES, MAX_UPLOAD_BYTES } from "@/config/documentTypes";
import { useUploadFile } from "@/hooks/useFiles";

function fileProblem(file) {
  if (!file) return null;
  const pdf = file.type === "application/pdf" || /\.pdf$/i.test(file.name);
  if (!pdf) return "Only PDF files can be uploaded.";
  if (file.size > MAX_UPLOAD_BYTES) return "That file is over 5 MB.";
  return null;
}

const sizeText = (b) => (b < 1024 * 1024 ? `${Math.max(1, Math.round(b / 1024))} KB` : `${(b / 1024 / 1024).toFixed(1)} MB`);

// Plain state, not react-hook-form: the dialog's fields are few and it is remounted each time it opens.
function UploadForm({ onDone, onCancel }) {
  const upload = useUploadFile();
  const inputRef = useRef(null);
  const [employee, setEmployee] = useState(null);
  const [type, setType] = useState("CONTRACT");
  const [expiresAt, setExpiresAt] = useState("");
  const [file, setFile] = useState(null);
  const [dragging, setDragging] = useState(false);
  const [tried, setTried] = useState(false);
  const [today] = useState(() => new Date().toLocaleDateString("en-CA"));

  const problems = {
    employee: !employee ? "Choose the employee this file belongs to." : null,
    file: !file ? "Choose a PDF to upload." : fileProblem(file),
    expiresAt: expiresAt && expiresAt < today ? "The expiry date is already in the past." : null,
  };
  const invalid = Object.values(problems).some(Boolean);
  const show = (key) => (tried || (key === "file" && file) || (key === "expiresAt" && expiresAt)) && problems[key];

  const pick = (f) => { if (f) setFile(f); };

  const submit = async (e) => {
    e.preventDefault();
    setTried(true);
    if (invalid) return;
    try {
      await upload.mutateAsync({ employeeId: employee.id, type, expiresAt: expiresAt || null, file });
      onDone();
    } catch {
      // the toast shows the server's message
    }
  };

  return (
    <form onSubmit={submit} noValidate className="space-y-4">
      <div className="space-y-1.5">
        <Label htmlFor="upload-employee" className="text-xs text-muted-foreground">Employee</Label>
        <EntityCombobox id="upload-employee" picker={employeePicker} value={employee} onChange={setEmployee} />
        {show("employee") && <p className="text-xs text-destructive">{problems.employee}</p>}
      </div>

      <div className="grid gap-4 sm:grid-cols-2">
        <div className="space-y-1.5">
          <Label htmlFor="upload-type" className="text-xs text-muted-foreground">Type</Label>
          <FormSelect id="upload-type" className="h-10" options={DOCUMENT_TYPES} value={type} onChange={setType} />
        </div>
        <div className="space-y-1.5">
          <Label htmlFor="upload-expires" className="text-xs text-muted-foreground">Expires on (optional)</Label>
          <Input id="upload-expires" type="date" className="h-10" min={today} value={expiresAt}
            aria-invalid={!!show("expiresAt") || undefined}
            onChange={(e) => setExpiresAt(e.target.value)} />
          {show("expiresAt")
            ? <p className="text-xs text-destructive">{problems.expiresAt}</p>
            : <p className="text-xs text-muted-foreground">For IDs, clearances and contracts with an end date.</p>}
        </div>
      </div>

      <div className="space-y-1.5">
        <span className="text-xs text-muted-foreground">File</span>
        {file ? (
          <div className={`flex items-center gap-3 rounded-lg border px-3 py-2.5 ${show("file") ? "border-destructive" : "border-zinc-200 dark:border-zinc-700"}`}>
            <FileText className="size-5 shrink-0 text-blue-600 dark:text-blue-300" />
            <div className="min-w-0 flex-1">
              <p className="truncate text-sm font-medium">{file.name}</p>
              <p className="text-xs text-muted-foreground">{sizeText(file.size)}</p>
            </div>
            <button type="button" aria-label="Remove file" onClick={() => setFile(null)}
              className="rounded-md p-1 text-zinc-500 hover:bg-zinc-100 dark:hover:bg-zinc-800">
              <X className="size-4" />
            </button>
          </div>
        ) : (
          <button
            type="button"
            onClick={() => inputRef.current?.click()}
            onDragOver={(e) => { e.preventDefault(); setDragging(true); }}
            onDragLeave={() => setDragging(false)}
            onDrop={(e) => { e.preventDefault(); setDragging(false); pick(e.dataTransfer.files?.[0]); }}
            className={`flex w-full cursor-pointer flex-col items-center justify-center gap-1.5 rounded-lg border-2 border-dashed px-4 py-8 text-center transition ${
              dragging
                ? "border-blue-500 bg-blue-50 dark:bg-blue-500/10"
                : show("file")
                  ? "border-destructive/60"
                  : "border-zinc-300 hover:border-zinc-400 dark:border-zinc-700 dark:hover:border-zinc-500"
            }`}
          >
            <UploadCloud className="size-6 text-zinc-500" />
            <span className="text-sm font-medium">Drop a PDF here, or click to choose</span>
            <span className="text-xs text-muted-foreground">PDF only, up to 5 MB</span>
          </button>
        )}
        <input ref={inputRef} type="file" accept="application/pdf" className="hidden"
          onChange={(e) => { pick(e.target.files?.[0]); e.target.value = ""; }} />
        {show("file") && <p className="text-xs text-destructive">{problems.file}</p>}
      </div>

      <DialogFooter>
        <Button type="button" variant="outline" size="lg" onClick={onCancel} disabled={upload.isPending}>Cancel</Button>
        <Button type="submit" size="lg" disabled={upload.isPending || (tried && invalid)}>
          {upload.isPending ? "Uploading…" : "Upload"}
        </Button>
      </DialogFooter>
    </form>
  );
}

function UploadFileDialog({ open, onOpenChange }) {
  return (
    <Dialog open={open} onOpenChange={onOpenChange}>
      <DialogContent className="sm:max-w-lg">
        <DialogHeader>
          <DialogTitle>Upload a file</DialogTitle>
          <DialogDescription>Add a PDF to an employee&apos;s record.</DialogDescription>
        </DialogHeader>
        {open && <UploadForm onDone={() => onOpenChange(false)} onCancel={() => onOpenChange(false)} />}
      </DialogContent>
    </Dialog>
  );
}

export default UploadFileDialog;

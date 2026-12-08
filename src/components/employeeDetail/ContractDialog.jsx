import { useRef, useState } from "react";
import { ExternalLink, FileText, UploadCloud, X } from "lucide-react";
import { Button } from "@/components/ui/button";
import {
  Dialog,
  DialogContent,
  DialogDescription,
  DialogHeader,
  DialogTitle,
} from "@/components/ui/dialog";
import Badge from "@/components/ui/Badge";
import { ListSkeleton } from "@/components/skeleton/shared/ListSkeleton";
import { MAX_UPLOAD_BYTES } from "@/config/documentTypes";
import { useContracts, useUploadContract } from "@/hooks/useContracts";
import { contractService } from "@/services/contractService";
import { formatBytes, formatDate } from "@/lib/format";
import { errorMessage } from "@/utils/apiError";

const ENDING_SOON_DAYS = 30;

function daysFromToday(iso) {
  const [y, m, d] = iso.split("-").map(Number);
  const now = new Date();
  const today = new Date(now.getFullYear(), now.getMonth(), now.getDate());
  return Math.round((new Date(y, m - 1, d) - today) / 86_400_000);
}

/** Where the contract period on the employee's record stands. */
function periodStatus(end) {
  if (!end) return { state: "open", label: "Open-ended", cls: "bg-zinc-100 text-zinc-600 dark:bg-zinc-800 dark:text-zinc-300" };
  const days = daysFromToday(end);
  if (days < 0) return { state: "ended", days, label: "Ended", cls: "bg-red-50 text-red-700 dark:bg-red-950/50 dark:text-red-300" };
  if (days <= ENDING_SOON_DAYS) {
    return {
      state: "soon",
      days,
      label: days === 0 ? "Ends today" : `Ends in ${days} day${days === 1 ? "" : "s"}`,
      cls: "bg-amber-50 text-amber-700 dark:bg-amber-950/50 dark:text-amber-300",
    };
  }
  return { state: "active", days, label: "Active", cls: "bg-emerald-50 text-emerald-700 dark:bg-emerald-950/50 dark:text-emerald-300" };
}

function fileProblem(file) {
  if (!file) return "Choose the contract file.";
  const pdf = file.type === "application/pdf" || /\.pdf$/i.test(file.name);
  if (!pdf) return "Only PDF files can be uploaded.";
  if (file.size > MAX_UPLOAD_BYTES) return "That file is over 5 MB.";
  return null;
}

function ContractPeriod({ start, end }) {
  if (!start && !end) {
    return <p className="text-sm text-muted-foreground">No contract dates on this employee&apos;s record.</p>;
  }
  const status = periodStatus(end);
  return (
    <div className="space-y-3">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <div>
          <p className="text-xs text-muted-foreground">Contract period</p>
          <p className="font-medium">
            {formatDate(start) ?? "—"} – {end ? formatDate(end) : "no end date"}
          </p>
        </div>
        <Badge cls={status.cls}>{status.label}</Badge>
      </div>
      {status.state === "ended" && (
        <p role="alert" className="rounded-lg border border-red-200 bg-red-50 px-4 py-3 text-sm text-red-700 dark:border-red-900 dark:bg-red-950/40 dark:text-red-300">
          This contract ended {-status.days} day{status.days === -1 ? "" : "s"} ago. If it was renewed, you can
          upload the new signed copy below.
        </p>
      )}
    </div>
  );
}

function UploadContractForm({ employeeId, onDone, onCancel }) {
  const upload = useUploadContract(employeeId);
  const inputRef = useRef(null);
  const [file, setFile] = useState(null);
  const [dragging, setDragging] = useState(false);
  const [tried, setTried] = useState(false);

  const problem = fileProblem(file);
  const show = (tried || !!file) && problem;

  const submit = async (e) => {
    e.preventDefault();
    setTried(true);
    if (problem) return;
    try {
      await upload.mutateAsync(file);
      onDone();
    } catch {
      // the toast shows the server's message
    }
  };

  return (
    <form onSubmit={submit} noValidate className="space-y-3">
      {file ? (
        <div className={`flex items-center gap-3 rounded-lg border px-3 py-2.5 ${show ? "border-destructive" : "border-zinc-200 dark:border-zinc-700"}`}>
          <FileText className="size-5 shrink-0 text-blue-600 dark:text-blue-300" />
          <div className="min-w-0 flex-1">
            <p className="truncate text-sm font-medium">{file.name}</p>
            <p className="text-xs text-muted-foreground">{formatBytes(file.size)}</p>
          </div>
          <button type="button" aria-label="Remove file" onClick={() => setFile(null)}
            className="cursor-pointer rounded-md p-1 text-zinc-500 hover:bg-zinc-100 dark:hover:bg-zinc-800">
            <X className="size-4" />
          </button>
        </div>
      ) : (
        <button
          type="button"
          onClick={() => inputRef.current?.click()}
          onDragOver={(e) => { e.preventDefault(); setDragging(true); }}
          onDragLeave={() => setDragging(false)}
          onDrop={(e) => { e.preventDefault(); setDragging(false); if (e.dataTransfer.files?.[0]) setFile(e.dataTransfer.files[0]); }}
          className={`flex w-full cursor-pointer flex-col items-center justify-center gap-1.5 rounded-lg border-2 border-dashed px-4 py-7 text-center transition ${
            dragging
              ? "border-blue-500 bg-blue-50 dark:bg-blue-500/10"
              : show
                ? "border-destructive/60"
                : "border-zinc-300 hover:border-zinc-400 dark:border-zinc-700 dark:hover:border-zinc-500"
          }`}
        >
          <UploadCloud className="size-6 text-zinc-500" />
          <span className="text-sm font-medium">Drop the contract here, or click to choose</span>
          <span className="text-xs text-muted-foreground">PDF only, up to 5 MB</span>
        </button>
      )}
      <input ref={inputRef} type="file" accept="application/pdf" className="hidden"
        onChange={(e) => { if (e.target.files?.[0]) setFile(e.target.files[0]); e.target.value = ""; }} />
      {show && <p className="text-xs text-destructive">{problem}</p>}

      <div className="flex justify-end gap-2">
        <Button type="button" variant="outline" size="lg" onClick={onCancel} disabled={upload.isPending}>Cancel</Button>
        <Button type="submit" size="lg" disabled={upload.isPending || (tried && !!problem)}>
          {upload.isPending ? "Uploading…" : "Upload"}
        </Button>
      </div>
    </form>
  );
}

function ViewPdfButton({ id, variant = "outline", children = "View PDF" }) {
  const [opening, setOpening] = useState(false);
  const open = async () => {
    setOpening(true);
    try {
      await contractService.open(id);
    } finally {
      setOpening(false);
    }
  };
  return (
    <Button variant={variant} onClick={open} disabled={opening}>
      <ExternalLink className="size-4" /> {opening ? "Opening…" : children}
    </Button>
  );
}

function ContractFiles({ employeeId, files }) {
  const [uploading, setUploading] = useState(false);
  const [current, ...older] = files;

  return (
    <div className="space-y-3">
      <p className="text-xs text-muted-foreground">Contract file</p>

      {uploading ? (
        <UploadContractForm employeeId={employeeId} onDone={() => setUploading(false)} onCancel={() => setUploading(false)} />
      ) : current ? (
        <div className="flex flex-wrap items-center gap-3 rounded-xl border border-zinc-200 p-3 dark:border-zinc-800">
          <span className="grid size-10 shrink-0 place-items-center rounded-lg bg-zinc-100 text-zinc-600 dark:bg-zinc-800 dark:text-zinc-300">
            <FileText className="size-5" />
          </span>
          <div className="min-w-0 flex-1">
            <p className="truncate font-medium">{current.fileName}</p>
            <p className="text-xs text-muted-foreground">
              Uploaded {formatDate(current.uploadedAt)}
              {current.sizeBytes != null && ` · ${formatBytes(current.sizeBytes)}`}
            </p>
          </div>
          <div className="flex gap-2">
            <Button variant="ghost" onClick={() => setUploading(true)}>Replace</Button>
            <ViewPdfButton id={current.id} variant="default" />
          </div>
        </div>
      ) : (
        <div className="flex flex-wrap items-center justify-between gap-3 rounded-xl border border-dashed border-zinc-300 p-4 dark:border-zinc-700">
          <div>
            <p className="font-medium">No contract file uploaded</p>
            <p className="text-sm text-muted-foreground">Optional. Upload a scan of the signed contract to keep it on record.</p>
          </div>
          <Button onClick={() => setUploading(true)}>
            <UploadCloud className="size-4" /> Upload contract
          </Button>
        </div>
      )}

      {older.length > 0 && (
        <div>
          <p className="mb-2 text-xs text-muted-foreground">Earlier files</p>
          <ul className="divide-y divide-zinc-100 rounded-xl border border-zinc-200 dark:divide-zinc-800 dark:border-zinc-800">
            {older.map((f) => (
              <li key={f.id} className="flex items-center gap-3 px-4 py-2">
                <div className="min-w-0 flex-1">
                  <p className="truncate text-sm">{f.fileName}</p>
                  <p className="text-xs text-muted-foreground">Uploaded {formatDate(f.uploadedAt)}</p>
                </div>
                <ViewPdfButton id={f.id} variant="ghost">View</ViewPdfButton>
              </li>
            ))}
          </ul>
        </div>
      )}
    </div>
  );
}

function ContractBody({ employeeId }) {
  const { data, isPending, isError, error, refetch } = useContracts(employeeId);

  if (isPending) return <ListSkeleton label="Loading contract…" rows={2} icon />;
  if (isError) {
    return (
      <div className="space-y-3">
        <p className="text-sm text-destructive">{errorMessage(error)}</p>
        <Button variant="outline" onClick={() => refetch()}>Try again</Button>
      </div>
    );
  }

  return (
    <div className="space-y-5">
      <ContractPeriod start={data.contractStart} end={data.contractEnd} />
      <hr className="border-zinc-200 dark:border-zinc-800" />
      <ContractFiles employeeId={employeeId} files={data.files ?? []} />
    </div>
  );
}

function ContractDialog({ open, onOpenChange, employee }) {
  return (
    <Dialog open={open} onOpenChange={onOpenChange}>
      <DialogContent className="sm:max-w-xl">
        <DialogHeader>
          <DialogTitle>Contract</DialogTitle>
          <DialogDescription>
            {employee?.name} · {employee?.employeeNumber}
          </DialogDescription>
        </DialogHeader>
        {open && <ContractBody employeeId={employee?.id} />}
      </DialogContent>
    </Dialog>
  );
}

export default ContractDialog;

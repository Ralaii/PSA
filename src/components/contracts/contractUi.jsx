import { useRef, useState } from "react";
import { ExternalLink, FileText, UploadCloud, X } from "lucide-react";
import { Button } from "@/components/ui/button";
import Badge from "@/components/ui/Badge";
import { contractService } from "@/services/contractService";
import { formatBytes } from "@/lib/format";
import { STATUS_CLS, STATUS_LABEL } from "./contractUtils";

export function ContractStatusBadge({ status }) {
  return <Badge cls={STATUS_CLS[status] ?? STATUS_CLS.ACTIVE}>{STATUS_LABEL[status] ?? status}</Badge>;
}

/** Drop zone / picker for one PDF. */
export function PdfPicker({ file, onChange, invalid }) {
  const inputRef = useRef(null);
  const [dragging, setDragging] = useState(false);

  return (
    <>
      {file ? (
        <div className={`flex items-center gap-3 rounded-lg border px-3 py-2.5 ${invalid ? "border-destructive" : "border-zinc-200 dark:border-zinc-700"}`}>
          <FileText className="size-5 shrink-0 text-blue-600 dark:text-blue-300" />
          <div className="min-w-0 flex-1">
            <p className="truncate text-sm font-medium">{file.name}</p>
            <p className="text-xs text-muted-foreground">{formatBytes(file.size)}</p>
          </div>
          <button type="button" aria-label="Remove file" onClick={() => onChange(null)}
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
          onDrop={(e) => { e.preventDefault(); setDragging(false); if (e.dataTransfer.files?.[0]) onChange(e.dataTransfer.files[0]); }}
          className={`flex w-full cursor-pointer flex-col items-center justify-center gap-1.5 rounded-lg border-2 border-dashed px-4 py-7 text-center transition ${
            dragging
              ? "border-blue-500 bg-blue-50 dark:bg-blue-500/10"
              : invalid
                ? "border-destructive/60"
                : "border-zinc-300 hover:border-zinc-400 dark:border-zinc-700 dark:hover:border-zinc-500"
          }`}
        >
          <UploadCloud className="size-6 text-zinc-500" />
          <span className="text-sm font-medium">Drop the scanned contract here, or click to choose</span>
          <span className="text-xs text-muted-foreground">PDF only, up to 5 MB</span>
        </button>
      )}
      <input ref={inputRef} type="file" accept="application/pdf" className="hidden"
        onChange={(e) => { if (e.target.files?.[0]) onChange(e.target.files[0]); e.target.value = ""; }} />
    </>
  );
}

export function ViewPdfButton({ id, variant = "outline", size, children = "View PDF" }) {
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
    <Button variant={variant} size={size} onClick={open} disabled={opening}>
      <ExternalLink className="size-4" /> {opening ? "Opening…" : children}
    </Button>
  );
}

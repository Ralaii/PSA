import { useRef, useState } from "react";
import { Button } from "@/components/ui/button";
import { documentService } from "@/services/documentService";
import {
  getErrorMessage, useDeleteDocument, useDocuments, useUploadDocument,
} from "@/hooks/useApplicationForm";
import FormSection from "./FormSection";
import { nativeSelectClass } from "./TextField";

const TYPES = [
  ["RESUME", "Resume"], ["CERTIFICATE", "Certificate"], ["GOVERNMENT_ID", "Government ID"],
  ["CLEARANCE", "Clearance"], ["MEDICAL", "Medical"], ["OTHER", "Other"],
];
const typeLabel = Object.fromEntries(TYPES);
const MAX_BYTES = 5 * 1024 * 1024;

export default function DocumentsSection({ disabled }) {
  const { data: docs = [], isPending } = useDocuments();
  const upload = useUploadDocument();
  const remove = useDeleteDocument();
  const [type, setType] = useState("RESUME");
  const [message, setMessage] = useState("");
  const inputRef = useRef(null);

  const onPick = (e) => {
    const file = e.target.files?.[0];
    e.target.value = ""; // lets the same file be picked again
    if (!file) return;
    if (!file.name.toLowerCase().endsWith(".pdf")) return setMessage("Only PDF files are allowed.");
    if (file.size > MAX_BYTES) return setMessage("File is too large (max 5 MB).");
    setMessage("");
    upload.mutate({ file, type }, { onError: (err) => setMessage(getErrorMessage(err)) });
  };

  return (
    <FormSection
      id="documents"
      title="Documents"
      action={
        <div className="flex items-center gap-2">
          <select aria-label="Document type" className={`${nativeSelectClass} w-40`} value={type} onChange={(e) => setType(e.target.value)} disabled={disabled}>
            {TYPES.map(([value, label]) => <option key={value} value={value}>{label}</option>)}
          </select>
          <Button type="button" size="sm" disabled={disabled || upload.isPending} onClick={() => inputRef.current?.click()}>
            {upload.isPending ? "Uploading..." : "Upload PDF"}
          </Button>
          <input ref={inputRef} type="file" accept="application/pdf" className="hidden" onChange={onPick} />
        </div>
      }
    >
      <p className="text-sm text-muted-foreground">
        Resumes, certificates, IDs and clearances. PDF only, 5 MB per file.
      </p>
      {message && <p className="text-sm text-destructive">{message}</p>}

      {isPending ? (
        <p className="text-sm text-muted-foreground">Loading documents...</p>
      ) : docs.length === 0 ? (
        <p className="text-sm text-muted-foreground">No documents uploaded yet.</p>
      ) : (
        <div className="divide-y rounded-md border">
          {docs.map((d) => (
            <div key={d.id} className="flex items-center justify-between gap-3 px-3 py-2 text-sm">
              <span className="min-w-0 flex-1 truncate">{d.fileName}</span>
              <span className="w-32 text-muted-foreground">{typeLabel[d.type] ?? d.type}</span>
              <span className="w-28 text-muted-foreground">{d.uploadedAt}</span>
              <div className="flex gap-2">
                <Button type="button" variant="outline" size="sm"
                  onClick={() => documentService.open(d.id).catch((err) => setMessage(getErrorMessage(err)))}>
                  Download
                </Button>
                <Button type="button" variant="outline" size="sm" disabled={disabled || remove.isPending}
                  onClick={() => remove.mutate(d.id, { onError: (err) => setMessage(getErrorMessage(err)) })}>
                  Delete
                </Button>
              </div>
            </div>
          ))}
        </div>
      )}
    </FormSection>
  );
}
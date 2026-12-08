// Mirrors the backend's DocumentType enum.
export const DOCUMENT_TYPES = [
  { value: "CONTRACT", label: "Contract" },
  { value: "RESUME", label: "Resume" },
  { value: "CERTIFICATE", label: "Certificate" },
  { value: "GOVERNMENT_ID", label: "Government ID" },
  { value: "CLEARANCE", label: "Clearance" },
  { value: "MEDICAL", label: "Medical" },
  { value: "OTHER", label: "Other" },
];

export const documentTypeLabel = (value) =>
  DOCUMENT_TYPES.find((t) => t.value === value)?.label ?? value;

export const MAX_UPLOAD_BYTES = 5 * 1024 * 1024;

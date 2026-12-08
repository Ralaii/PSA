import { Label } from "@/components/ui/label";

export function Field({ label, htmlFor, error, hint, children }) {
  return (
    <div className="flex min-w-0 flex-col gap-1.5">
      <Label htmlFor={htmlFor} className="text-xs text-muted-foreground">{label}</Label>
      {children}
      {error ? (
        <p className="text-xs text-destructive">{error.message}</p>
      ) : hint ? (
        <p className="text-xs text-muted-foreground">{hint}</p>
      ) : null}
    </div>
  );
}

export function SectionTitle({ children }) {
  return <h3 className="mb-3 text-sm font-medium">{children}</h3>;
}
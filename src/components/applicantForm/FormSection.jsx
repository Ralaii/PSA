import { useContext, useEffect } from "react";
import { SaveStatusContext } from "@/utils/SaveStatusContext";

export default function FormSection({ id, title, status = "idle", error, action, children }) {
  const report = useContext(SaveStatusContext);
  useEffect(() => {
    report(id, status);
  }, [id, status, report]);

  return (
    <section className="space-y-4 py-6">
      <div className="flex items-center justify-between gap-3">
        <h2 className="text-base font-semibold">{title}</h2>
        <div className="flex items-center gap-3">
          {status === "saving" && <span className="text-sm text-muted-foreground">Saving...</span>}
          {status === "saved" && <span className="text-sm text-emerald-600">Saved</span>}
          {status === "error" && (
            <span className="text-sm text-destructive">{error || "Couldn't save"}</span>
          )}
          {action}
        </div>
      </div>
      {children}
    </section>
  );
}
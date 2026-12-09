import { useState } from "react";
import { Download, Printer } from "lucide-react";
import { Button } from "@/components/ui/button";
import {
  Dialog,
  DialogContent,
  DialogDescription,
  DialogHeader,
  DialogTitle,
} from "@/components/ui/dialog";
import { useLogContactListExport, useSurveyContactList } from "@/hooks/useProject";
import { CONTACT_COLUMNS, contactCells, downloadContactCsv, printContactList } from "@/utils/contactList";

const th = "whitespace-nowrap border-b border-zinc-200 px-3 py-2 text-left text-xs font-semibold uppercase tracking-wide text-zinc-500 dark:border-zinc-800 dark:text-zinc-400";

/** A survey's members with their contact details: on screen, printed, or as an Excel file. */
function SurveyContactListDialog({ open, onOpenChange, projectId, projectName }) {
  const [includeFormer, setIncludeFormer] = useState(false);
  const [problem, setProblem] = useState("");
  const logExport = useLogContactListExport(projectId);
  const { data, isPending, isError, isPlaceholderData } = useSurveyContactList(projectId, includeFormer, { enabled: open });
  const rows = data?.rows ?? [];

  // Every download or printout is recorded in the audit log first; if that fails, nothing is exported.
  const exportAs = async (format) => {
    setProblem("");
    const win = format === "PRINT" ? window.open("", "_blank") : null;
    if (format === "PRINT" && !win) {
      setProblem("The print window was blocked. Allow pop-ups for this site and try again.");
      return;
    }
    try {
      await logExport.mutateAsync({ format, includeFormer });
    } catch {
      win?.close();
      setProblem("Couldn't record the export in the audit log, so it was stopped. Try again.");
      return;
    }
    if (format === "PRINT") printContactList(data, win);
    else downloadContactCsv(data);
  };
  const busy = !data || isPlaceholderData || logExport.isPending;

  return (
    <Dialog open={open} onOpenChange={onOpenChange}>
      <DialogContent className="flex max-h-[90dvh] flex-col sm:max-w-6xl">
        <DialogHeader>
          <DialogTitle>Contact list</DialogTitle>
          <DialogDescription>
            {projectName} · {isPending ? "loading…" : `${rows.length} ${rows.length === 1 ? "member" : "members"}`}
          </DialogDescription>
        </DialogHeader>

        <div className="flex flex-wrap items-center justify-between gap-3">
          <label className="flex cursor-pointer items-center gap-2 text-sm">
            <input
              type="checkbox"
              className="size-4 cursor-pointer"
              checked={includeFormer}
              onChange={(e) => setIncludeFormer(e.target.checked)}
            />
            Include former members
          </label>
          <div className="flex gap-2">
            <Button variant="outline" onClick={() => exportAs("EXCEL")} disabled={busy}>
              <Download className="size-4" />
              Download for Excel
            </Button>
            <Button onClick={() => exportAs("PRINT")} disabled={busy}>
              <Printer className="size-4" />
              Print
            </Button>
          </div>
        </div>
        {problem && <p role="alert" className="text-sm text-destructive">{problem}</p>}

        <div className={`min-h-0 flex-1 overflow-auto rounded-lg border border-zinc-200 dark:border-zinc-800 ${isPlaceholderData ? "opacity-60" : ""}`}>
          {isPending ? (
            <p className="p-6 text-center text-sm text-muted-foreground">Loading…</p>
          ) : isError ? (
            <p className="p-6 text-center text-sm text-destructive">Couldn&apos;t load the contact list.</p>
          ) : rows.length === 0 ? (
            <p className="p-6 text-center text-sm text-muted-foreground">
              {includeFormer ? "No one has been on this survey yet." : "No current members. Tick “Include former members” to see past ones."}
            </p>
          ) : (
            <table className="w-full min-w-240 text-sm">
              <thead className="sticky top-0 bg-white dark:bg-zinc-900">
                <tr>{CONTACT_COLUMNS.map((c) => <th key={c.key} className={th}>{c.label}</th>)}</tr>
              </thead>
              <tbody className="divide-y divide-zinc-100 dark:divide-zinc-800">
                {rows.map((r, i) => {
                  const cells = contactCells(r, i);
                  return (
                    <tr key={`${r.employeeId}-${r.startDate}-${i}`} className={r.current ? "" : "text-muted-foreground"}>
                      {CONTACT_COLUMNS.map((c) => (
                        <td key={c.key} className={`px-3 py-2 align-top ${c.key === "no" ? "tabular-nums text-zinc-400" : ""} ${c.key === "address" ? "min-w-56" : "whitespace-nowrap"}`}>
                          {cells[c.key] || "—"}
                        </td>
                      ))}
                    </tr>
                  );
                })}
              </tbody>
            </table>
          )}
        </div>
        <p className="text-xs text-muted-foreground">
          Personal contact details: share the printout or file only with people who need it. Each download and
          printout is recorded in the audit log.
        </p>
      </DialogContent>
    </Dialog>
  );
}

export default SurveyContactListDialog;

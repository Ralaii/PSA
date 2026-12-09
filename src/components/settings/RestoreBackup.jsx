import { useState } from "react";
import { useQueryClient } from "@tanstack/react-query";
import { AlertTriangle, Download, Upload } from "lucide-react";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import ConfirmDialog from "@/components/ui/ConfirmDialog";
import { useDownloadBackup, useRestoreBackup } from "@/hooks/useBackup";
import { logoutRequest } from "@/services/authService";
import { formatBytes } from "@/lib/format";

const CONFIRM_WORD = "RESTORE";

/**
 * Super Admin only. Replaces everything in the system with a backup ZIP, then signs everyone out.
 * A data-only copy of the current data must be downloaded first, as a way back.
 */
function RestoreBackup() {
  const queryClient = useQueryClient();
  const safetyCopy = useDownloadBackup();
  const restore = useRestoreBackup();
  const [file, setFile] = useState(null);
  const [savedCopy, setSavedCopy] = useState(false);
  const [typed, setTyped] = useState("");
  const [confirming, setConfirming] = useState(false);
  const [progress, setProgress] = useState(0);
  const [error, setError] = useState("");

  const ready = file && savedCopy && typed === CONFIRM_WORD && !restore.isPending;

  const downloadSafetyCopy = () =>
    safetyCopy.mutate({ files: false }, { onSuccess: () => setSavedCopy(true) });

  const run = () => {
    setError("");
    setProgress(0);
    restore.mutate(
      { file, onProgress: setProgress },
      {
        onSuccess: async () => {
          // every session was removed with the old data: sign this browser out too
          try {
            await logoutRequest();
          } catch {
            // the session is already gone
          }
          queryClient.clear();
          window.location.assign("/login");
        },
        onError: (err) => {
          setConfirming(false);
          setError(err?.data?.message ?? "");
        },
      }
    );
  };

  return (
    <div className="space-y-4 px-5 py-4 text-sm">
      <div className="flex gap-3 rounded-lg border border-red-200 bg-red-50 p-3 text-red-800 dark:border-red-900/60 dark:bg-red-950/40 dark:text-red-200">
        <AlertTriangle className="mt-0.5 size-4 shrink-0" />
        <div className="space-y-1">
          <p className="font-medium">Restoring replaces everything in the system with the backup.</p>
          <p>
            Employees, contracts, surveys, accounts, files and the audit log go back to how they were when the backup was
            made; anything added since is lost. Everyone, you included, is signed out and signs in with the passwords
            they had then. Only a backup from the same version of the app can be restored.
          </p>
        </div>
      </div>

      <ol className="space-y-4">
        <li className="space-y-2">
          <p className="font-medium text-zinc-900 dark:text-zinc-100">1. Save a copy of the current data</p>
          <p className="text-muted-foreground">A quick data-only backup, so you can go back if the restore isn&apos;t what you wanted.</p>
          <Button variant="outline" onClick={downloadSafetyCopy} disabled={safetyCopy.isPending}>
            <Download className="size-4" />
            {safetyCopy.isPending ? "Preparing…" : savedCopy ? "Downloaded ✓ (download again)" : "Download current data"}
          </Button>
        </li>

        <li className="space-y-2">
          <p className="font-medium text-zinc-900 dark:text-zinc-100">2. Choose the backup ZIP</p>
          <Input
            type="file"
            accept=".zip,application/zip"
            onChange={(e) => {
              setFile(e.target.files?.[0] ?? null);
              setError("");
            }}
            className="max-w-md cursor-pointer"
          />
          {file && (
            <p className="text-xs text-muted-foreground">
              {file.name} · {formatBytes(file.size)}
            </p>
          )}
        </li>

        <li className="space-y-2">
          <label htmlFor="restore-confirm" className="block font-medium text-zinc-900 dark:text-zinc-100">
            3. Type {CONFIRM_WORD} to confirm
          </label>
          <Input
            id="restore-confirm"
            value={typed}
            onChange={(e) => setTyped(e.target.value)}
            autoComplete="off"
            className="max-w-48 font-mono"
          />
        </li>
      </ol>

      {error && <p role="alert" className="text-destructive">{error}</p>}

      <Button variant="destructive" size="lg" disabled={!ready} onClick={() => setConfirming(true)}>
        <Upload className="size-4" />
        {restore.isPending ? `Restoring… ${progress < 100 ? `${progress}% uploaded` : "loading data"}` : "Restore backup"}
      </Button>
      {!savedCopy && file && <p className="text-xs text-muted-foreground">Download the current data first (step 1).</p>}

      <ConfirmDialog
        open={confirming}
        onOpenChange={setConfirming}
        title="Restore this backup?"
        description={file ? `Everything in the system will be replaced with ${file.name}. This can't be undone except by restoring the copy you just saved.` : ""}
        confirmLabel="Restore and sign everyone out"
        destructive
        loading={restore.isPending}
        onConfirm={run}
      />
    </div>
  );
}

export default RestoreBackup;

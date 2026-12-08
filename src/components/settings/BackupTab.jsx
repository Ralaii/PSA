import { Database, Download } from "lucide-react";
import { Button } from "@/components/ui/button";
import { Skeleton } from "@/components/ui/skeleton";
import { useBackupInfo, useDownloadBackup } from "@/hooks/useBackup";
import { formatBytes } from "@/lib/format";
import { SettingsSection } from "./SettingsUi";

const formatWhen = (iso) =>
  new Date(iso).toLocaleString("en-US", { dateStyle: "medium", timeStyle: "short" });

function BackupTab() {
  const { data, isPending, isError } = useBackupInfo();
  const download = useDownloadBackup();

  return (
    <SettingsSection
      icon={Database}
      title="Backup"
      description="Download a copy of everything in the system to keep somewhere safe."
    >
      <div className="flex flex-wrap items-center justify-between gap-4 px-5 py-4">
        <div className="min-w-0 space-y-1 text-sm">
          <p className="font-medium text-zinc-900 dark:text-zinc-100">Last backup</p>
          {isPending ? (
            <Skeleton className="h-4 w-48" />
          ) : isError ? (
            <p className="text-destructive">Couldn&apos;t load backup details.</p>
          ) : data.lastBackupAt ? (
            <p className="text-muted-foreground">
              {formatWhen(data.lastBackupAt)}
              {data.lastBackupBy && ` by ${data.lastBackupBy}`}
            </p>
          ) : (
            <p className="text-muted-foreground">No backup downloaded yet.</p>
          )}
        </div>
        <Button size="lg" onClick={() => download.mutate()} disabled={download.isPending}>
          <Download className="size-4" />
          {download.isPending ? "Preparing…" : "Download backup"}
        </Button>
      </div>

      <div className="space-y-2 px-5 py-4 text-sm text-muted-foreground">
        <p className="font-medium text-zinc-900 dark:text-zinc-100">What&apos;s in the ZIP</p>
        <ul className="list-disc space-y-1 pl-5">
          <li>A spreadsheet (CSV) for every database table: employees, projects, positions, contracts, accounts and the audit trail.</li>
          <li>
            Every stored document that isn&apos;t in the Trash
            {data && ` (${data.documents} ${data.documents === 1 ? "file" : "files"}, ${formatBytes(data.documentsBytes)})`}.
          </li>
          <li>Passwords and sign-in sessions are left out.</li>
        </ul>
        <p className="pt-1">
          Keep the file somewhere only admins can open: it holds personal details of every employee.
          Restoring from a backup isn&apos;t done here; a developer restores the database if it&apos;s ever needed.
        </p>
      </div>
    </SettingsSection>
  );
}

export default BackupTab;

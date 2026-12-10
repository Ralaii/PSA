import { Database, Download, History } from "lucide-react";
import { Button } from "@/components/ui/button";
import { Skeleton } from "@/components/ui/skeleton";
import { useBackupInfo, useDownloadBackup } from "@/hooks/useBackup";
import { useMe } from "@/hooks/useMe";
import { ROLE } from "@/config/constant/role";
import { formatBytes } from "@/lib/format";
import { SettingsSection } from "./SettingsUi";
import RestoreBackup from "./RestoreBackup";

const formatWhen = (iso) =>
  new Date(iso).toLocaleString("en-US", { dateStyle: "medium", timeStyle: "short" });

function BackupTab() {
  const { data, isPending, isError } = useBackupInfo();
  const { data: me } = useMe();
  const download = useDownloadBackup();
  const isSuper = me?.role === ROLE.SUPERADMIN;

  return (
    <div className="space-y-8">
      <SettingsSection
        icon={Database}
        title="Backup"
        description="Download a copy of everything in the system to keep somewhere safe."
      >
        <div className="flex flex-wrap items-center justify-between gap-4 px-5 py-4">
          <div className="min-w-0 space-y-1 text-sm">
            <p className="font-medium text-zinc-900 dark:text-zinc-100">Last backup</p>
            {isPending ? (
              <Skeleton className="my-0.5 h-4 w-48" />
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
            {data?.lastRestoreAt && (
              <p className="text-xs text-muted-foreground">
                Last restored {formatWhen(data.lastRestoreAt)}
                {data.lastRestoreBy && ` by ${data.lastRestoreBy}`}
              </p>
            )}
          </div>
          <div className="flex flex-wrap gap-2">
            <Button variant="outline" size="lg" onClick={() => download.mutate({ files: false })} disabled={download.isPending}>
              Data only
            </Button>
            <Button size="lg" onClick={() => download.mutate({ files: true })} disabled={download.isPending}>
              <Download className="size-4" />
              {download.isPending ? "Preparing…" : "Download backup"}
            </Button>
          </div>
        </div>

        <div className="space-y-2 px-5 py-4 text-sm text-muted-foreground">
          <p className="font-medium text-zinc-900 dark:text-zinc-100">What&apos;s in the ZIP</p>
          <ul className="list-disc space-y-1 pl-5">
            <li>
              <span className="font-medium text-zinc-700 dark:text-zinc-300">Spreadsheets</span>: one file per list, ready to
              open in Excel: employees (with length of service and contact details), contracts, surveys and their members,
              COE requests, files, positions, branches, accounts and the audit log. Names and dates are written out.
            </li>
            <li>
              <span className="font-medium text-zinc-700 dark:text-zinc-300">Files</span>: every stored document that
              isn&apos;t in the Trash, in a folder per person
              {data && ` (${data.documents} ${data.documents === 1 ? "file" : "files"}, ${formatBytes(data.documentsBytes)})`}.
              &ldquo;Data only&rdquo; leaves these out.
            </li>
            <li>
              <span className="font-medium text-zinc-700 dark:text-zinc-300">database/data.sql</span>: every record, used to
              restore the system. It includes password hashes so accounts still work after a restore.
            </li>
          </ul>
          <p className="pt-1">
            Keep the file somewhere only admins can open: it holds personal details of every employee and every
            account&apos;s password hash.
          </p>
        </div>
      </SettingsSection>

      {isSuper && (
        <SettingsSection
          icon={History}
          title="Restore"
          description="Put the system back to how it was in a backup. Super Admin only."
        >
          <RestoreBackup />
        </SettingsSection>
      )}
    </div>
  );
}

export default BackupTab;

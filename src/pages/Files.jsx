import { useState } from "react";
import { BsChevronLeft, BsChevronRight } from "react-icons/bs";
import { Search, Upload, X } from "lucide-react";
import { toast } from "sonner";
import { Toolbar, ToolButton } from "@/components/ui/Toolbar";
import ActionButton from "@/components/ui/ActionButton";
import { Button } from "@/components/ui/button";
import { FormSelect } from "@/components/ui/FormSelect";
import {
  Dialog,
  DialogContent,
  DialogDescription,
  DialogFooter,
  DialogHeader,
  DialogTitle,
} from "@/components/ui/dialog";
import FilesTable from "@/components/files/FilesTable";
import UploadFileDialog from "@/components/files/UploadFileDialog";
import { useFiles, useTrashFile } from "@/hooks/useFiles";
import { useDebounced } from "@/hooks/useDebounced";
import { DEBOUNCE } from "@/config/debounce";
import { DOCUMENT_TYPES } from "@/config/documentTypes";
import { fileService } from "@/services/fileService";
import { errorMessage } from "@/utils/apiError";

const PAGE_SIZE = 25;
const EXPIRY_TABS = [
  { value: "", label: "All files" },
  { value: "expiring", label: "Expiring soon" },
  { value: "expired", label: "Expired" },
];
const TYPE_OPTIONS = [{ value: "", label: "All types" }, ...DOCUMENT_TYPES];

function Files() {
  const [q, setQ] = useState("");
  const [type, setType] = useState("");
  const [expiry, setExpiry] = useState("");
  const [page, setPage] = useState(0);
  const [uploadOpen, setUploadOpen] = useState(false);
  const [toTrash, setToTrash] = useState(null);

  const search = useDebounced(q.trim(), DEBOUNCE.search);
  const { data, isPending, isError, isPlaceholderData } = useFiles({ q: search, type, expiry, page, size: PAGE_SIZE });
  const trash = useTrashFile();

  const files = data?.content ?? [];
  const total = data?.totalElements ?? 0;
  const start = total ? page * PAGE_SIZE + 1 : 0;
  const end = Math.min((page + 1) * PAGE_SIZE, total);
  const filtered = !!(search || type || expiry);

  const filter = (setter) => (value) => { setter(value); setPage(0); };

  const open = (f) => fileService.open(f.id).catch((err) => toast.error(errorMessage(err)));

  const confirmTrash = async () => {
    try {
      await trash.mutateAsync(toTrash.id);
      if (files.length === 1 && page > 0) setPage((p) => p - 1);
    } catch { /* toast */ }
    setToTrash(null);
  };

  return (
    <>
      <Toolbar
        left={
          <label className="relative w-72 max-w-full">
            <span className="sr-only">Search files</span>
            <Search className="pointer-events-none absolute left-3 top-1/2 size-4 -translate-y-1/2 text-zinc-500" />
            <input
              value={q}
              onChange={(e) => filter(setQ)(e.target.value)}
              placeholder="Search by file, owner or employee no."
              className="h-9 w-full rounded-full border border-zinc-200 bg-white pl-9 pr-8 text-sm outline-none focus-visible:border-ring focus-visible:ring-3 focus-visible:ring-ring/50 dark:border-zinc-700 dark:bg-zinc-900"
            />
            {q && (
              <button type="button" aria-label="Clear search" onClick={() => filter(setQ)("")}
                className="absolute right-2 top-1/2 -translate-y-1/2 rounded-full p-1 text-zinc-500 hover:bg-zinc-200 dark:hover:bg-zinc-800">
                <X className="size-3.5" />
              </button>
            )}
          </label>
        }
        right={
          <>
            <ActionButton icon={Upload} label="Upload File" onClick={() => setUploadOpen(true)} />
            {total > 0 && <span className="hidden px-2 text-xs text-zinc-500 sm:inline">{start} - {end} of {total}</span>}
            <ToolButton icon={<BsChevronLeft />} label="Newer" onClick={() => setPage((p) => p - 1)}
              disabled={page === 0 || isPlaceholderData} />
            <ToolButton icon={<BsChevronRight />} label="Older" onClick={() => setPage((p) => p + 1)}
              disabled={end >= total || isPlaceholderData} />
          </>
        }
      />

      <div className="mt-6 space-y-4">
        <div className="flex flex-wrap items-center justify-between gap-3">
          <div role="tablist" aria-label="Expiry" className="flex gap-1.5">
            {EXPIRY_TABS.map((t) => (
              <button
                key={t.value || "all"}
                type="button"
                role="tab"
                aria-selected={expiry === t.value}
                onClick={() => filter(setExpiry)(t.value)}
                className={`cursor-pointer rounded-lg px-3.5 py-1.5 text-sm font-medium transition ${
                  expiry === t.value
                    ? "bg-zinc-200 text-zinc-900 dark:bg-zinc-800 dark:text-white"
                    : "text-zinc-500 hover:text-zinc-900 dark:text-zinc-400 dark:hover:text-zinc-100"
                }`}
              >
                {t.label}
              </button>
            ))}
          </div>
          <div className="w-48">
            <FormSelect aria-label="Document type" className="h-9" placeholder="All types"
              options={TYPE_OPTIONS} value={type} onChange={filter(setType)} />
          </div>
        </div>

        <FilesTable
          files={files}
          isPending={isPending}
          isError={isError}
          filtered={filtered}
          dimmed={isPlaceholderData}
          onOpen={open}
          onTrash={setToTrash}
          onUpload={() => setUploadOpen(true)}
        />
      </div>

      <UploadFileDialog open={uploadOpen} onOpenChange={setUploadOpen} />

      <Dialog open={!!toTrash} onOpenChange={(o) => !o && !trash.isPending && setToTrash(null)}>
        <DialogContent showCloseButton={false}>
          <DialogHeader>
            <DialogTitle>Move “{toTrash?.fileName}” to Trash?</DialogTitle>
            <DialogDescription>
              It will disappear from Files and from the owner&apos;s documents. An admin can restore it from the
              Trash within 30 days.
            </DialogDescription>
          </DialogHeader>
          <DialogFooter>
            <Button variant="outline" size="lg" onClick={() => setToTrash(null)} disabled={trash.isPending}>Cancel</Button>
            <Button variant="destructive" size="lg" onClick={confirmTrash} disabled={trash.isPending}>
              {trash.isPending ? "Moving…" : "Move to Trash"}
            </Button>
          </DialogFooter>
        </DialogContent>
      </Dialog>
    </>
  );
}

export default Files;

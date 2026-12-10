import { useState } from "react";
import { useSearchParams } from "react-router";
import { BsChevronLeft, BsChevronRight } from "react-icons/bs";
import { FileBadge, SearchX, Upload } from "lucide-react";
import { toast } from "sonner";
import ToolbarSearch from "@/components/ui/ToolbarSearch";
import { Toolbar, ToolButton } from "@/components/ui/Toolbar";
import ActionButton from "@/components/ui/ActionButton";
import { Button } from "@/components/ui/button";
import { FormSelect } from "@/components/ui/FormSelect";
import { Tabs, TabsList, TabsTrigger } from "@/components/ui/tabs";
import { pillTabClass } from "@/components/ui/pillTabs";
import EmptyState from "@/components/ui/EmptyState";
import CoeRequestTableSkeleton from "@/components/coe/CoeRequestTableSkeleton";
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
import CoeRequestTable from "@/components/coe/CoeRequestTable";
import { useContractFiles, useFiles, useTrashFile } from "@/hooks/useFiles";
import { useAllCoeRequests } from "@/hooks/useHr";
import { useDebounced } from "@/hooks/useDebounced";
import { DEBOUNCE } from "@/config/debounce";
import { DOCUMENT_TYPES } from "@/config/documentTypes";
import { fileService } from "@/services/fileService";
import { errorMessage } from "@/utils/apiError";

const PAGE_SIZE = 25;
const MAIN_TABS = [
  { value: "all", label: "All" },
  { value: "contracts", label: "Contracts" },
  { value: "coe", label: "COE" },
];
const TAB_VALUES = MAIN_TABS.map((t) => t.value);
// Files › Contracts: by the contract's end date (extensions included), else the file's "Expires on"
const CONTRACT_STATUS_TABS = [
  { value: "", label: "All" },
  { value: "active", label: "Active" },
  { value: "expiring", label: "Expiring soon" },
  { value: "expired", label: "Expired" },
];
const TYPE_OPTIONS = [{ value: "", label: "All types" }, ...DOCUMENT_TYPES];
const SEARCH_PLACEHOLDER = {
  all: "Search by file, owner or employee no.",
  contracts: "Search by file, owner or employee no.",
  coe: "Search name, employee no., COE or ref no.",
};

const subTab = (selected) =>
  `cursor-pointer rounded-lg px-3.5 py-1.5 text-sm font-medium transition ${
    selected
      ? "bg-zinc-200 text-zinc-900 dark:bg-zinc-800 dark:text-white"
      : "text-zinc-500 hover:text-zinc-900 dark:text-zinc-400 dark:hover:text-zinc-100"
  }`;

/** Saved COEs (from the COE request log) for Files › COE. View only; the log is managed on the Employee page. */
function CoeFiles({ data, isPending, isError, isPlaceholderData, query }) {
  const rows = data?.content ?? [];
  if (isPending) {
    return (
      <div className="rounded-xl border border-zinc-200 bg-white dark:border-zinc-800 dark:bg-zinc-900">
        <CoeRequestTableSkeleton showEmployee />
      </div>
    );
  }
  if (isError) return <p className="py-10 text-center text-sm text-red-500">Couldn&apos;t load the COEs.</p>;
  if (rows.length === 0) {
    return query ? (
      <EmptyState bordered icon={SearchX} title="No matching COEs" body={`Nothing matches “${query}”.`} />
    ) : (
      <EmptyState bordered icon={FileBadge} title="No saved COEs yet"
        body="When a COE request is logged from Employee › COE, the COE is saved here." />
    );
  }
  return (
    <div className="rounded-xl border border-zinc-200 bg-white dark:border-zinc-800 dark:bg-zinc-900">
      <CoeRequestTable rows={rows} showEmployee readOnly dimmed={isPlaceholderData} />
    </div>
  );
}

function Files() {
  const [searchParams, setSearchParams] = useSearchParams();
  const requested = searchParams.get("tab");
  const tab = TAB_VALUES.includes(requested) ? requested : "all";

  const [q, setQ] = useState("");
  const [type, setType] = useState("");
  const [contractStatus, setContractStatus] = useState("");
  const [pages, setPages] = useState({ all: 0, contracts: 0, coe: 0 });
  const [uploadOpen, setUploadOpen] = useState(false);
  const [toTrash, setToTrash] = useState(null);

  const page = pages[tab];
  const setPage = (fn) => setPages((p) => ({ ...p, [tab]: typeof fn === "function" ? fn(p[tab]) : fn }));
  const resetPages = () => setPages({ all: 0, contracts: 0, coe: 0 });

  const search = useDebounced(q.trim(), DEBOUNCE.search);
  const all = useFiles({ q: search, type, page: pages.all, size: PAGE_SIZE }, { enabled: tab === "all" });
  const contracts = useContractFiles(
    { q: search, status: contractStatus, page: pages.contracts, size: PAGE_SIZE },
    { enabled: tab === "contracts" },
  );
  const coe = useAllCoeRequests({ q: search, withPdf: true, page: pages.coe, size: PAGE_SIZE, enabled: tab === "coe" });
  const trash = useTrashFile();

  const current = { all, contracts, coe }[tab];
  const files = current.data?.content ?? [];
  const total = current.data?.totalElements ?? 0;
  const start = total ? page * PAGE_SIZE + 1 : 0;
  const end = Math.min((page + 1) * PAGE_SIZE, total);

  const changeTab = (value) =>
    setSearchParams((prev) => {
      const next = new URLSearchParams(prev);
      if (value === "all") next.delete("tab");
      else next.set("tab", value);
      return next;
    }, { replace: true });

  const filter = (setter) => (value) => { setter(value); resetPages(); };

  const open = (f) => fileService.open(f.id).catch((err) => toast.error(errorMessage(err)));

  const confirmTrash = async () => {
    try {
      await trash.mutateAsync(toTrash.id);
      if (files.length === 1 && page > 0) setPage((p) => p - 1);
    } catch { /* toast */ }
    setToTrash(null);
  };

  const fileTable = (byContractEnd) => (
    <FilesTable
      files={files}
      isPending={current.isPending}
      isError={current.isError}
      filtered={!!(search || (byContractEnd ? contractStatus : type))}
      dimmed={current.isPlaceholderData}
      onOpen={open}
      onTrash={setToTrash}
      onUpload={() => setUploadOpen(true)}
      byContractEnd={byContractEnd}
    />
  );

  return (
    <>
      <Toolbar
        left={
          <>
            <ToolbarSearch value={q} onChange={filter(setQ)} label="Search files"
              placeholder={SEARCH_PLACEHOLDER[tab]} className="w-56 lg:w-72" />
            <span className="mx-1 h-5 w-px shrink-0 bg-zinc-200 dark:bg-zinc-700" aria-hidden="true" />
            <Tabs value={tab} onValueChange={changeTab}>
              <TabsList className="h-auto gap-1.5 bg-transparent p-0">
                {MAIN_TABS.map((t) => (
                  <TabsTrigger key={t.value} value={t.value} className={pillTabClass}>
                    {t.label}
                  </TabsTrigger>
                ))}
              </TabsList>
            </Tabs>
          </>
        }
        right={
          <>
            {tab !== "coe" && <ActionButton icon={Upload} label="Upload File" onClick={() => setUploadOpen(true)} />}
            {total > 0 && <span className="hidden px-2 text-xs text-zinc-500 sm:inline">{start} - {end} of {total}</span>}
            <ToolButton icon={<BsChevronLeft />} label="Newer" onClick={() => setPage((p) => p - 1)}
              disabled={page === 0 || current.isPlaceholderData} />
            <ToolButton icon={<BsChevronRight />} label="Older" onClick={() => setPage((p) => p + 1)}
              disabled={end >= total || current.isPlaceholderData} />
          </>
        }
      />

      <div className="mt-6 space-y-4">
        {tab === "all" && (
          <>
            <div className="flex justify-end">
              <div className="w-48">
                <FormSelect aria-label="Document type" className="h-9" placeholder="All types"
                  options={TYPE_OPTIONS} value={type} onChange={filter(setType)} />
              </div>
            </div>
            {fileTable(false)}
          </>
        )}

        {tab === "contracts" && (
          <>
            <div className="flex flex-wrap items-center justify-between gap-3">
              <div role="tablist" aria-label="Contract status" className="flex gap-1.5">
                {CONTRACT_STATUS_TABS.map((t) => (
                  <button
                    key={t.value || "all"}
                    type="button"
                    role="tab"
                    aria-selected={contractStatus === t.value}
                    onClick={() => filter(setContractStatus)(t.value)}
                    className={subTab(contractStatus === t.value)}
                  >
                    {t.label}
                  </button>
                ))}
              </div>
              <p className="text-xs text-muted-foreground">
                By the contract&apos;s end date (with extensions); files not attached to a contract use their expiry date.
                Expiring soon = within 30 days.
              </p>
            </div>
            {fileTable(true)}
          </>
        )}

        {tab === "coe" && (
          <CoeFiles data={coe.data} isPending={coe.isPending} isError={coe.isError}
            isPlaceholderData={coe.isPlaceholderData} query={search} />
        )}
      </div>

      <UploadFileDialog open={uploadOpen} onOpenChange={setUploadOpen} />

      <Dialog open={!!toTrash} onOpenChange={(o) => !o && !trash.isPending && setToTrash(null)}>
        <DialogContent showCloseButton={false}>
          <DialogHeader>
            <DialogTitle>Move “{toTrash?.fileName}” to Trash?</DialogTitle>
            <DialogDescription>
              It will disappear from Files and from the owner&apos;s documents. An admin can restore it from the
              Trash at any time.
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

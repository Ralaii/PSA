import { useState } from "react";
import { Link } from "react-router";
import { BsChevronLeft, BsChevronRight } from "react-icons/bs";
import { ArrowDown, ArrowUp, FileSignature, Plus, UploadCloud } from "lucide-react";
import { Button } from "@/components/ui/button";
import ContractFileDialog from "@/components/contracts/ContractFileDialog";
import ActionButton from "@/components/ui/ActionButton";
import NewContractDialog from "@/components/contracts/NewContractDialog";
import ToolbarSearch from "@/components/ui/ToolbarSearch";
import { Toolbar, ToolButton } from "@/components/ui/Toolbar";
import { TableSkeleton } from "@/components/skeleton/shared/TableSkeleton";
import { ContractStatusBadge, ViewPdfButton } from "@/components/contracts/contractUi";
import { UNSATISFACTORY_CLS } from "@/components/contracts/contractUtils";
import Badge from "@/components/ui/Badge";
import { useContractList, useContracts } from "@/hooks/useContracts";
import { useDebounced } from "@/hooks/useDebounced";
import { DEBOUNCE } from "@/config/debounce";
import { formatDate } from "@/lib/format";

const PAGE_SIZE = 25;
const STATUS_TABS = [
  { value: "", label: "All" },
  { value: "ACTIVE", label: "Active" },
  { value: "END_OF_CONTRACT", label: "End of Contract" },
  { value: "UNSATISFACTORY", label: "Unsatisfactory" },
];
const th = "px-4 py-3 text-left text-xs font-semibold uppercase tracking-wide text-zinc-500 dark:text-zinc-400";

/**
 * Upload the scanned contract for a row, or attach a contract PDF already on the person's record
 * (those are loaded only while the dialog is open).
 */
function UploadContractDialog({ row, open, onOpenChange }) {
  const { data } = useContracts(row?.employeeId, { enabled: open });
  return (
    <ContractFileDialog
      open={open}
      onOpenChange={onOpenChange}
      employeeId={row?.employeeId}
      target={row && { id: row.id, startDate: row.startDate, endDate: row.endDate, parentId: null, file: null }}
      files={data?.files ?? []}
    />
  );
}

/** All contracts, one row each (extensions included in the end date), sorted by end date. */
function Contracts() {
  const [q, setQ] = useState("");
  const [status, setStatus] = useState("");
  const [sort, setSort] = useState("endAsc");
  const [page, setPage] = useState(0);
  const [adding, setAdding] = useState(false);
  // the row stays set while the dialog fades out; `uploadOpen` alone opens and closes it
  const [uploadFor, setUploadFor] = useState(null);
  const [uploadOpen, setUploadOpen] = useState(false);

  const search = useDebounced(q.trim(), DEBOUNCE.search);
  const flagged = status === "UNSATISFACTORY";
  const { data, isPending, isError, isPlaceholderData } = useContractList({
    q: search,
    status: flagged ? "" : status,
    unsatisfactory: flagged,
    sort,
    page,
    size: PAGE_SIZE,
  });

  const rows = data?.content ?? [];
  const total = data?.totalElements ?? 0;
  const start = total ? page * PAGE_SIZE + 1 : 0;
  const end = Math.min((page + 1) * PAGE_SIZE, total);
  const filter = (setter) => (value) => { setter(value); setPage(0); };
  const SortIcon = sort === "endAsc" ? ArrowUp : ArrowDown;

  return (
    <>
      <Toolbar
        left={
          <ToolbarSearch value={q} onChange={filter(setQ)} label="Search contracts"
            placeholder="Search by name, employee no. or position" />
        }
        right={
          <>
            <ActionButton icon={Plus} label="Add contract" onClick={() => setAdding(true)} />
            {total > 0 && <span className="hidden px-2 text-xs text-zinc-500 sm:inline">{start} - {end} of {total}</span>}
            <ToolButton icon={<BsChevronLeft />} label="Previous" onClick={() => setPage((p) => p - 1)}
              disabled={page === 0 || isPlaceholderData} />
            <ToolButton icon={<BsChevronRight />} label="Next" onClick={() => setPage((p) => p + 1)}
              disabled={end >= total || isPlaceholderData} />
          </>
        }
      />

      <div className="mt-6 space-y-4">
        <div role="tablist" aria-label="Contract status" className="flex gap-1.5">
          {STATUS_TABS.map((t) => (
            <button
              key={t.value || "all"}
              type="button"
              role="tab"
              aria-selected={status === t.value}
              onClick={() => filter(setStatus)(t.value)}
              className={`cursor-pointer rounded-lg px-3.5 py-1.5 text-sm font-medium transition ${
                status === t.value
                  ? "bg-zinc-200 text-zinc-900 dark:bg-zinc-800 dark:text-white"
                  : "text-zinc-500 hover:text-zinc-900 dark:text-zinc-400 dark:hover:text-zinc-100"
              }`}
            >
              {t.label}
            </button>
          ))}
        </div>

        {isPending ? (
          <TableSkeleton
            label="Loading contracts…"
            headers={[
              { label: "Employee", cell: "two" },
              { label: "Contract", cell: "two" },
              { label: "Start", width: "w-32" },
              { label: "End", cell: "two", width: "w-40" },
              { label: "Status", cell: "badge", width: "w-36" },
              { label: "", cell: "button", align: "right", width: "w-44" },
            ]}
            tableClassName="w-full min-w-[760px] table-fixed text-left text-sm"
          />
        ) : isError ? (
          <p className="py-10 text-center text-sm text-red-500">Couldn&apos;t load the contracts.</p>
        ) : rows.length === 0 ? (
          <div className="flex flex-col items-center justify-center rounded-xl border border-dashed border-zinc-300 bg-white px-6 py-16 text-center dark:border-zinc-700 dark:bg-zinc-900">
            <div className="mb-4 flex size-12 items-center justify-center rounded-full bg-zinc-100 text-zinc-500 dark:bg-zinc-800 dark:text-zinc-400">
              <FileSignature className="size-5" />
            </div>
            <p className="font-medium text-zinc-900 dark:text-zinc-100">
              {search || status ? "No contracts match these filters" : "No contracts yet"}
            </p>
            <p className="mt-1 max-w-sm text-sm text-muted-foreground">
              {search || status ? "Try a different search or filter." : "Click Add contract and choose the employee, or add one from their Contracts tab."}
            </p>
          </div>
        ) : (
          <div className={`overflow-x-auto rounded-xl border border-zinc-200 bg-white transition-opacity dark:border-zinc-800 dark:bg-zinc-900 ${isPlaceholderData ? "opacity-60" : ""}`}>
            <table className="w-full min-w-[760px] table-fixed text-left text-sm">
              <colgroup>
                <col />
                <col />
                <col className="w-32" />
                <col className="w-40" />
                <col className="w-36" />
                <col className="w-44" />
              </colgroup>
              <thead className="border-b border-zinc-200 dark:border-zinc-800">
                <tr>
                  <th className={th}>Employee</th>
                  <th className={th}>Contract</th>
                  <th className={th}>Start</th>
                  <th className={th} aria-sort={sort === "endAsc" ? "ascending" : "descending"}>
                    <button type="button" onClick={() => filter(setSort)(sort === "endAsc" ? "endDesc" : "endAsc")}
                      className="inline-flex cursor-pointer items-center gap-1 uppercase hover:text-zinc-900 dark:hover:text-zinc-100">
                      End <SortIcon className="size-3.5" />
                    </button>
                  </th>
                  <th className={th}>Status</th>
                  <th className={th}><span className="sr-only">Contract file</span></th>
                </tr>
              </thead>
              <tbody className="divide-y divide-zinc-200 dark:divide-zinc-800">
                {rows.map((r) => (
                  <tr key={r.id} className="hover:bg-hover dark:hover:bg-zinc-800/40">
                    <td className="max-w-0 px-4 py-3">
                      <Link to={`/employee/${r.employeeId}?tab=contracts`} className="group block min-w-0">
                        <span className="block truncate font-medium text-zinc-900 group-hover:underline dark:text-zinc-100">{r.name}</span>
                        <span className="block text-xs text-muted-foreground">{r.employeeNumber}</span>
                      </Link>
                    </td>
                    <td className="max-w-0 px-4 py-3">
                      <span className="block truncate text-zinc-800 dark:text-zinc-200">{r.title || r.positionName}</span>
                      {r.title && <span className="block truncate text-xs text-muted-foreground">{r.positionName}</span>}
                    </td>
                    <td className="whitespace-nowrap px-4 py-3 text-zinc-700 dark:text-zinc-300">{formatDate(r.startDate)}</td>
                    <td className="whitespace-nowrap px-4 py-3 text-zinc-700 dark:text-zinc-300">
                      {formatDate(r.effectiveEndDate) ?? "No end date"}
                      {r.extensionCount > 0 && (
                        <span className="block text-xs text-muted-foreground">
                          {r.extensionCount} extension{r.extensionCount === 1 ? "" : "s"}
                        </span>
                      )}
                    </td>
                    <td className="px-4 py-3">
                      <div className="flex flex-wrap gap-1">
                        <ContractStatusBadge status={r.status} />
                        {r.unsatisfactory && <Badge cls={UNSATISFACTORY_CLS}>Unsatisfactory</Badge>}
                      </div>
                    </td>
                    <td className="whitespace-nowrap px-4 py-3 text-right">
                      {r.fileId ? (
                        <ViewPdfButton id={r.fileId} variant="ghost" size="sm">View Contract</ViewPdfButton>
                      ) : (
                        <Button variant="ghost" size="sm" onClick={() => { setUploadFor(r); setUploadOpen(true); }}>
                          <UploadCloud className="size-4" /> Upload Contract
                        </Button>
                      )}
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </div>

      <NewContractDialog open={adding} onOpenChange={setAdding} />
      <UploadContractDialog row={uploadFor} open={uploadOpen} onOpenChange={setUploadOpen} />
    </>
  );
}

export default Contracts;

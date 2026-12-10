import { Fragment, useState } from "react";
import { ChevronDown, ChevronLeft, ChevronRight, History, Search, X } from "lucide-react";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { FormSelect } from "@/components/ui/FormSelect";
import { useAuditLogs } from "@/hooks/useAppSettings";
import { useDebounced } from "@/hooks/useDebounced";
import { DEBOUNCE } from "@/config/debounce";
import { errorMessage } from "@/utils/apiError";
import { SettingsSection } from "./SettingsUi";
import {
  ACTION_OPTIONS,
  ACTION_TONE,
  TYPE_OPTIONS,
  describe,
  detailRows,
  formatWhen,
  formatWhenFull,
  summary,
} from "./auditFormat";
import { SkeletonTableRows } from "@/components/skeleton/shared/TableSkeleton";

const PAGE_SIZE = 25;
const NO_FILTERS = { user: "", action: "", entityType: "", from: "", to: "" };

const TONE_CLASS = {
  green: "bg-emerald-50 text-emerald-700 ring-emerald-600/20 dark:bg-emerald-500/10 dark:text-emerald-300",
  blue: "bg-blue-50 text-blue-700 ring-blue-600/20 dark:bg-blue-500/10 dark:text-blue-300",
  amber: "bg-amber-50 text-amber-800 ring-amber-600/20 dark:bg-amber-500/10 dark:text-amber-300",
  red: "bg-red-50 text-red-700 ring-red-600/20 dark:bg-red-500/10 dark:text-red-300",
  gray: "bg-zinc-100 text-zinc-700 ring-zinc-500/20 dark:bg-zinc-800 dark:text-zinc-300",
};

function ActionBadge({ action }) {
  const label = ACTION_OPTIONS.find((o) => o.value === action)?.label ?? action;
  return (
    <span className={`inline-flex shrink-0 items-center rounded-md px-1.5 py-0.5 text-[11px] font-medium ring-1 ring-inset ${TONE_CLASS[ACTION_TONE[action] ?? "gray"]}`}>
      {label}
    </span>
  );
}

const show = (v) => (v === null || v === undefined || v === "" ? "—" : String(v));

function Details({ log }) {
  const rows = detailRows(log);
  return (
    <div className="space-y-3 bg-zinc-50 px-5 py-4 text-sm dark:bg-zinc-950/40">
      {rows.length > 0 ? (
        <dl className="grid gap-x-6 gap-y-2 sm:grid-cols-[10rem_minmax(0,1fr)]">
          {rows.map((r) => (
            <Fragment key={r.key}>
              <dt className="text-muted-foreground">{r.label}</dt>
              <dd className="min-w-0 break-words">
                {r.masked ? (
                  <span className="italic text-muted-foreground">Changed (number hidden)</span>
                ) : "value" in r ? (
                  show(r.value)
                ) : (
                  <>
                    <span className="text-muted-foreground line-through decoration-zinc-400">{show(r.from)}</span>
                    <span className="mx-2 text-muted-foreground" aria-hidden="true">→</span>
                    <span className="sr-only"> changed to </span>
                    <span className="font-medium">{show(r.to)}</span>
                  </>
                )}
              </dd>
            </Fragment>
          ))}
        </dl>
      ) : (
        <p className="text-muted-foreground">No extra details were recorded.</p>
      )}
      <p className="text-xs text-muted-foreground">
        {formatWhenFull(log.createdAt)}
        {log.actorUsername && <> · @{log.actorUsername}</>}
        {log.ipAddress && <> · IP {log.ipAddress}</>}
      </p>
    </div>
  );
}

function LogRow({ log, open, onToggle }) {
  const extra = summary(log);
  const who = log.actorName ?? log.actorUsername ?? "System";
  return (
    <>
      <tr
        className="cursor-pointer border-t border-zinc-100 align-top hover:bg-hover dark:border-zinc-800 dark:hover:bg-zinc-800/40"
        onClick={onToggle}
      >
        <td className="whitespace-nowrap px-5 py-3 text-zinc-600 dark:text-zinc-400" title={formatWhenFull(log.createdAt)}>
          {formatWhen(log.createdAt)}
        </td>
        <td className="max-w-52 px-3 py-3">
          <p className="truncate font-medium text-zinc-900 dark:text-zinc-100">{who}</p>
          {log.actorName && log.actorUsername && log.actorName.toLowerCase() !== log.actorUsername.toLowerCase() && (
            <p className="text-xs text-muted-foreground">@{log.actorUsername}</p>
          )}
        </td>
        <td className="px-3 py-3">
          <div className="flex items-start gap-2">
            <ActionBadge action={log.action} />
            <div className="min-w-0">
              <p className="text-zinc-900 dark:text-zinc-100">{describe(log)}</p>
              {extra && <p className="text-xs text-muted-foreground">{extra}</p>}
            </div>
          </div>
        </td>
        <td className="w-10 py-3 pr-4 text-right">
          <button
            type="button"
            aria-expanded={open}
            aria-label={open ? "Hide details" : "Show details"}
            onClick={(e) => { e.stopPropagation(); onToggle(); }}
            className="rounded-md p-1 text-zinc-500 hover:bg-zinc-200 dark:hover:bg-zinc-700"
          >
            <ChevronDown className={`size-4 transition-transform ${open ? "rotate-180" : ""}`} />
          </button>
        </td>
      </tr>
      {open && (
        <tr>
          <td colSpan={4} className="p-0">
            <Details log={log} />
          </td>
        </tr>
      )}
    </>
  );
}

function AuditTrailTab() {
  const [filters, setFilters] = useState(NO_FILTERS);
  const [page, setPage] = useState(0);
  const [openId, setOpenId] = useState(null);

  const user = useDebounced(filters.user.trim(), DEBOUNCE.search);
  const dateError = filters.from && filters.to && filters.to < filters.from;
  // an end date before the start date is ignored until it's fixed
  const params = { ...filters, user, to: dateError ? "" : filters.to, page, size: PAGE_SIZE };
  const { data, isPending, isError, error, isFetching, refetch } = useAuditLogs(params);

  const setFilter = (key) => (value) => {
    setFilters((f) => ({ ...f, [key]: value }));
    setPage(0);
    setOpenId(null);
  };
  const filtered = Object.values(filters).some(Boolean);

  const logs = data?.content ?? [];
  const total = data?.totalElements ?? 0;
  const start = total ? page * PAGE_SIZE + 1 : 0;
  const end = Math.min((page + 1) * PAGE_SIZE, total);

  return (
    <SettingsSection
      icon={History}
      title="Audit trail"
      description="Who did what and when: created and edited employees, generated COEs, uploaded files and settings changes."
      bodyClassName=""
    >
      {/* filters */}
      <div className="flex flex-wrap items-end gap-3 border-b border-zinc-200 p-4 dark:border-zinc-800">
        <label className="relative min-w-48 flex-1">
          <span className="sr-only">Search by username</span>
          <Search className="pointer-events-none absolute left-3 top-1/2 size-4 -translate-y-1/2 text-muted-foreground" />
          <Input
            value={filters.user}
            onChange={(e) => setFilter("user")(e.target.value)}
            placeholder="Search by username"
            className="h-10 pl-9"
          />
        </label>
        <div className="w-44">
          <FormSelect aria-label="Action" className="h-10" placeholder="All actions"
            options={[{ value: "", label: "All actions" }, ...ACTION_OPTIONS]}
            value={filters.action} onChange={setFilter("action")} />
        </div>
        <div className="w-44">
          <FormSelect aria-label="Record type" className="h-10" placeholder="All records"
            options={[{ value: "", label: "All records" }, ...TYPE_OPTIONS]}
            value={filters.entityType} onChange={setFilter("entityType")} />
        </div>
        <div className="flex items-center gap-2">
          <Input type="date" aria-label="From date" className="h-10 w-38"
            value={filters.from} max={filters.to || undefined}
            onChange={(e) => setFilter("from")(e.target.value)} />
          <span className="text-sm text-muted-foreground">to</span>
          <Input type="date" aria-label="To date" className="h-10 w-38" aria-invalid={dateError || undefined}
            value={filters.to} min={filters.from || undefined}
            onChange={(e) => setFilter("to")(e.target.value)} />
        </div>
        {filtered && (
          <Button variant="ghost" size="lg" onClick={() => { setFilters(NO_FILTERS); setPage(0); }}>
            <X className="size-4" /> Clear
          </Button>
        )}
      </div>

      {/* table */}
      <div className={`overflow-x-auto transition-opacity ${isFetching && !isPending ? "opacity-60" : ""}`}>
        <table className="w-full min-w-[640px] text-left text-sm">
          <thead className="text-xs font-medium text-muted-foreground">
            <tr>
              <th scope="col" className="w-40 px-5 py-2.5 font-medium">When</th>
              <th scope="col" className="w-52 px-3 py-2.5 font-medium">User</th>
              <th scope="col" className="px-3 py-2.5 font-medium">Action</th>
              <th scope="col" className="w-10"><span className="sr-only">Details</span></th>
            </tr>
          </thead>
          <tbody>
            {isPending ? (
              <SkeletonTableRows
                rows={8}
                columns={[
                  { pad: "px-5 py-3" },
                  { cell: "two", pad: "px-3 py-3" },
                  { cell: "two", pad: "px-3 py-3" },
                  { cell: "check", align: "right", pad: "w-10 py-3 pr-4" },
                ]}
              />
            ) : isError ? (
              <tr>
                <td colSpan={4} className="px-5 py-10 text-center">
                  <p className="text-sm text-destructive">{errorMessage(error)}</p>
                  <Button variant="outline" className="mt-3" onClick={() => refetch()}>Try again</Button>
                </td>
              </tr>
            ) : logs.length === 0 ? (
              <tr>
                <td colSpan={4} className="px-5 py-12 text-center text-sm text-muted-foreground">
                  {filtered ? "No activity matches these filters." : "No activity recorded yet."}
                </td>
              </tr>
            ) : (
              logs.map((log) => (
                <LogRow
                  key={log.id}
                  log={log}
                  open={openId === log.id}
                  onToggle={() => setOpenId((id) => (id === log.id ? null : log.id))}
                />
              ))
            )}
          </tbody>
        </table>
      </div>

      {/* paging */}
      {total > 0 && (
        <div className="flex items-center justify-end gap-2 border-t border-zinc-200 px-4 py-2.5 text-xs text-muted-foreground dark:border-zinc-800">
          <span className="mr-2">{start}–{end} of {total.toLocaleString()}</span>
          <Button variant="ghost" size="icon" aria-label="Newer" disabled={page === 0}
            onClick={() => { setPage((p) => p - 1); setOpenId(null); }}>
            <ChevronLeft className="size-4" />
          </Button>
          <Button variant="ghost" size="icon" aria-label="Older" disabled={end >= total}
            onClick={() => { setPage((p) => p + 1); setOpenId(null); }}>
            <ChevronRight className="size-4" />
          </Button>
        </div>
      )}
    </SettingsSection>
  );
}

export default AuditTrailTab;

import { useState } from "react";
import { CalendarPlus, FileText, MessageSquareText, Pencil, Plus, UploadCloud } from "lucide-react";
import { Button } from "@/components/ui/button";
import { ListSkeleton } from "@/components/skeleton/shared/ListSkeleton";
import { useContracts } from "@/hooks/useContracts";
import { formatDate, formatEnum } from "@/lib/format";
import { formatServiceLength } from "@/utils/employee";
import ReviewFlagBadge from "@/components/employeeDetail/ReviewFlagBadge";
import { errorMessage } from "@/utils/apiError";
import ContractFormDialog from "./ContractFormDialog";
import ExtensionDialog from "./ExtensionDialog";
import ContractFileDialog from "./ContractFileDialog";
import EvaluationDialog from "./EvaluationDialog";
import RehireWarning from "./RehireWarning";
import Badge from "@/components/ui/Badge";
import { ContractStatusBadge, ViewPdfButton } from "./contractUi";
import { UNSATISFACTORY_CLS, period } from "./contractUtils";

const maxDate = (a, b) => (!a ? b : !b ? a : a > b ? a : b);

/** The end an extension (at index i) must start after: the contract's end or an earlier extension's. */
function endBefore(contract, i) {
  return contract.extensions.slice(0, i).reduce((end, x) => maxDate(end, x.endDate), contract.endDate);
}

function FileRow({ item, onUpload }) {
  return item.file ? (
    <div className="flex flex-wrap items-center gap-2 text-sm">
      <FileText className="size-4 text-zinc-500" />
      <span className="min-w-0 max-w-64 truncate">{item.file.fileName}</span>
      <ViewPdfButton id={item.file.id} variant="ghost" size="sm">View</ViewPdfButton>
      <Button variant="ghost" size="sm" onClick={onUpload}>Replace</Button>
    </div>
  ) : (
    <Button variant="ghost" size="sm" onClick={onUpload}>
      <UploadCloud className="size-4" /> Upload scan
    </Button>
  );
}

function ContractCard({ c, onEdit, onExtend, onEditExtension, onUpload, onRemarks }) {
  return (
    <li className="rounded-xl border border-zinc-200 p-4 dark:border-zinc-800">
      <div className="flex flex-wrap items-start justify-between gap-3">
        <div className="min-w-0">
          <p className="font-medium">{c.title || c.positionName}</p>
          <p className="text-sm text-muted-foreground">
            {c.title ? `${c.positionName} · ` : ""}{formatEnum(c.employmentCategory)}
          </p>
        </div>
        <div className="flex flex-wrap gap-1.5">
          {c.unsatisfactory && <Badge cls={UNSATISFACTORY_CLS}>Unsatisfactory</Badge>}
          <ContractStatusBadge status={c.status} />
        </div>
      </div>

      <dl className="mt-3 grid gap-x-6 gap-y-2 text-sm sm:grid-cols-2">
        <div>
          <dt className="text-xs text-muted-foreground">Contract period</dt>
          <dd>{period(c.startDate, c.endDate)}</dd>
        </div>
        {c.extensions.length > 0 && (
          <div>
            <dt className="text-xs text-muted-foreground">With extensions, ends</dt>
            <dd>{formatDate(c.effectiveEndDate) ?? "no end date"}</dd>
          </div>
        )}
        <div className="sm:col-span-2">
          <dt className="text-xs text-muted-foreground">Survey(s)</dt>
          <dd>{c.projects.length ? c.projects.map((p) => p.name).join(", ") : "—"}</dd>
        </div>
        {(c.trainingStart || c.trainingEnd || c.trainingHours != null) && (
          <div className="sm:col-span-2">
            <dt className="text-xs text-muted-foreground">Training</dt>
            <dd>
              {c.trainingStart || c.trainingEnd ? period(c.trainingStart, c.trainingEnd) : ""}
              {c.trainingHours != null && `${c.trainingStart || c.trainingEnd ? " · " : ""}${c.trainingHours} hour${c.trainingHours === 1 ? "" : "s"}`}
            </dd>
          </div>
        )}
        {(c.remarks || c.unsatisfactory) && (
          <div className="sm:col-span-2">
            <dt className="text-xs text-muted-foreground">
              Remarks
              {c.evaluatedBy && ` · ${c.evaluatedBy}${c.evaluatedAt ? `, ${formatDate(c.evaluatedAt)}` : ""}`}
            </dt>
            {c.unsatisfactory && (
              <dd className="text-red-700 dark:text-red-300">Unsatisfactory: {c.unsatisfactoryReason}</dd>
            )}
            {c.remarks && <dd className="whitespace-pre-line">{c.remarks}</dd>}
          </div>
        )}
      </dl>

      <div className="mt-3 flex flex-wrap items-center justify-between gap-2 border-t border-zinc-100 pt-3 dark:border-zinc-800">
        <FileRow item={c} onUpload={() => onUpload(c)} />
        <div className="flex flex-wrap gap-2">
          <Button variant="outline" size="sm" onClick={() => onRemarks(c)}>
            <MessageSquareText className="size-3.5" /> Remarks
          </Button>
          <Button variant="outline" size="sm" onClick={() => onEdit(c)}>
            <Pencil className="size-3.5" /> Edit
          </Button>
          <Button variant="outline" size="sm" onClick={() => onExtend(c)} disabled={!c.endDate}
            title={c.endDate ? undefined : "Set an end date before extending"}>
            <CalendarPlus className="size-3.5" /> Add extension
          </Button>
        </div>
      </div>

      {c.extensions.length > 0 && (
        <ol className="mt-3 space-y-2">
          {c.extensions.map((x, i) => (
            <li key={x.id} className="flex flex-wrap items-center justify-between gap-2 rounded-lg bg-zinc-50 px-3 py-2 text-sm dark:bg-zinc-900">
              <div>
                <span className="text-xs text-muted-foreground">Extension {i + 1} · </span>
                {period(x.startDate, x.endDate)}
              </div>
              <div className="flex flex-wrap items-center gap-1">
                <FileRow item={x} onUpload={() => onUpload(x)} />
                <Button variant="ghost" size="sm" onClick={() => onEditExtension(c, x, i)}>
                  <Pencil className="size-3.5" /> Edit
                </Button>
              </div>
            </li>
          ))}
        </ol>
      )}
    </li>
  );
}

/** Employee > Contracts tab: every contract with its extensions, scans and surveys. */
function EmployeeContractsContent({ employee }) {
  const { data, isPending, isError, error, refetch } = useContracts(employee.id);
  const [form, setForm] = useState(null); // { contract? }
  const [ext, setExt] = useState(null); // { contract, extension?, after }
  const [upload, setUpload] = useState(null); // contract or extension
  const [remarksFor, setRemarksFor] = useState(null);

  if (isPending) return <ListSkeleton label="Loading contracts…" rows={2} icon />;
  if (isError) {
    return (
      <div className="space-y-3">
        <p className="text-sm text-destructive">{errorMessage(error)}</p>
        <Button variant="outline" onClick={() => refetch()}>Try again</Button>
      </div>
    );
  }

  const contracts = data.contracts ?? [];
  const files = data.files ?? [];
  const flags = data.rehireFlags ?? [];
  const latestEnd = contracts.reduce((end, c) => maxDate(end, c.effectiveEndDate), null);

  return (
    <div className="space-y-4">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <div className="space-y-0.5">
          <p className="flex flex-wrap items-center gap-2 text-sm">
            <span className="text-muted-foreground">Length of service:</span>
            <span className="font-medium">
              {formatServiceLength(data.serviceLength) ?? "—"}
              {data.serviceLength?.days ? ` (${data.serviceLength.days.toLocaleString()} days)` : ""}
            </span>
            <ReviewFlagBadge serviceLength={data.serviceLength} />
          </p>
          <p className="text-xs text-muted-foreground">
            {contracts.length} contract{contracts.length === 1 ? "" : "s"}, newest first. Counts every contract and
            extension day, gaps excluded; 30 days = 1 month, 12 months = 1 year.
          </p>
        </div>
        <Button onClick={() => setForm({})}>
          <Plus className="size-4" /> Add contract
        </Button>
      </div>

      <RehireWarning flags={flags} />

      {contracts.length === 0 ? (
        <p className="rounded-xl border border-dashed border-zinc-300 p-6 text-center text-sm text-muted-foreground dark:border-zinc-700">
          No contracts on record yet.
        </p>
      ) : (
        <ul className="space-y-3">
          {contracts.map((c) => (
            <ContractCard
              key={c.id}
              c={c}
              onEdit={(contract) => setForm({ contract })}
              onExtend={(contract) => setExt({ contract, after: contract.effectiveEndDate })}
              onEditExtension={(contract, extension, i) => setExt({ contract, extension, after: endBefore(contract, i) })}
              onUpload={setUpload}
              onRemarks={setRemarksFor}
            />
          ))}
        </ul>
      )}

      {files.length > 0 && (
        <div>
          <p className="mb-2 text-xs text-muted-foreground">Other contract files (not attached to a contract)</p>
          <ul className="divide-y divide-zinc-100 rounded-xl border border-zinc-200 dark:divide-zinc-800 dark:border-zinc-800">
            {files.map((f) => (
              <li key={f.id} className="flex items-center gap-3 px-4 py-2">
                <div className="min-w-0 flex-1">
                  <p className="truncate text-sm">{f.fileName}</p>
                  <p className="text-xs text-muted-foreground">Uploaded {formatDate(f.uploadedAt)}</p>
                </div>
                <ViewPdfButton id={f.id} variant="ghost">View</ViewPdfButton>
              </li>
            ))}
          </ul>
        </div>
      )}

      <ContractFormDialog
        open={!!form}
        onOpenChange={(o) => !o && setForm(null)}
        employeeId={employee.id}
        contract={form?.contract}
        latestEnd={latestEnd}
        rehireFlags={flags}
      />
      <ExtensionDialog
        open={!!ext}
        onOpenChange={(o) => !o && setExt(null)}
        employeeId={employee.id}
        contract={ext?.contract}
        extension={ext?.extension}
        after={ext?.after}
      />
      <EvaluationDialog
        open={!!remarksFor}
        onOpenChange={(o) => !o && setRemarksFor(null)}
        employeeId={employee.id}
        contract={remarksFor}
      />
      <ContractFileDialog
        open={!!upload}
        onOpenChange={(o) => !o && setUpload(null)}
        employeeId={employee.id}
        target={upload}
        files={files}
      />
    </div>
  );
}

export default EmployeeContractsContent;

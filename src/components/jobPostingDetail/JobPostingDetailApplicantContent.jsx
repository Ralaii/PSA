import { useState, useMemo } from "react";
import { formatDate, getInitials } from "@/utils/format";
import { useJobPostingApplicants } from "@/hooks/useJobPosting";
import { APPLICATION_STATUS_LABELS, APPLICATION_STATUS_ORDER, JOB_APPLICATION_STATUS_STYLES } from "@/config/job/jobPostingStatus";
import { ListSkeleton } from "@/components/skeleton/shared/ListSkeleton";

const PAGE_SIZE = 25;

const ROW_GRID =
  "grid grid-cols-2 gap-x-4 gap-y-2 sm:grid-cols-[minmax(0,2fr)_1fr_1fr_1fr_1fr] sm:items-center";

function ApplicationStatusBadge({ status }) {
  return (
    <span
      className={`inline-block rounded-full px-2.5 py-0.5 text-xs font-medium ${
        JOB_APPLICATION_STATUS_STYLES[status] ?? "bg-muted text-muted-foreground"
      }`}
    >
      {APPLICATION_STATUS_LABELS[status] ?? status}
    </span>
  );
}

function JobPostingApplicantsContent({ job }) {
  const [filter, setFilter] = useState("ALL");
  const [page, setPage] = useState(0);

  const { data, isPending, isError } = useJobPostingApplicants(job.id, {
    page,
    size: PAGE_SIZE,
    status: filter === "ALL" ? undefined : filter,
  });

  const handleFilter = (value) => {
    setFilter(value);
    setPage(0);
  };

  const chips = useMemo(() => {
    return [
      { value: "ALL", 
        label: "All", 
        count: job.applicantCount ?? 0 },
      ...APPLICATION_STATUS_ORDER.map((s) => ({
        value: s,
        label: APPLICATION_STATUS_LABELS[s],
        count: job.statusCounts?.[s] ?? 0,
      }))
      .filter((c) => c.count > 0), // Only show chips for statuses that have applicants || If you want to show all statuses, remove this filter
    ];
  }, [job.applicantCount, job.statusCounts]);


  const applicants = data?.content ?? [];

  return (
    <section className="rounded-xl border bg-card text-card-foreground">
      <div className="flex flex-col gap-3 border-b px-5 py-3">
        <h2 className="text-base font-semibold">Applicants</h2>

        <div className="flex w-full min-w-0 flex-nowrap gap-2 overflow-x-auto no-scrollbar">
          {chips.map((c) => (
            <button
              key={c.value}
              type="button"
              onClick={() => handleFilter(c.value)}
              aria-pressed={filter === c.value}
              className={`cursor-pointer rounded-full px-3 py-1 text-xs font-medium transition-none shrink-0 ${
                filter === c.value
                  ? "bg-psa-navy text-white dark:bg-zinc-100 dark:text-zinc-900"
                  : "bg-zinc-200 hover:bg-zinc-300 dark:bg-zinc-800 dark:hover:bg-zinc-700"
              }`}
            >
              {c.label} {c.count}
            </button>
          ))}
        </div>
      </div>

      {isPending && (
        <ListSkeleton label="Loading applicants…" rows={4} icon rowClassName="px-5 py-3"
          trailing={["h-4 w-20", "h-5 w-20 rounded-full", "h-4 w-10", "h-4 w-20"]} />
      )}
      {isError && (
        <p className="p-8 text-center text-sm text-muted-foreground">
          Failed to load applicants.
        </p>
      )}

      {data && applicants.length === 0 && (
        <p className="p-8 text-center text-sm text-muted-foreground">
          {filter === "ALL" ? "No applicants yet." : "No applicants with this status."}
        </p>
      )}

      {data && applicants.length > 0 && (
        <div>
          <div
            className={`${ROW_GRID} hidden border-b px-5 py-2 text-xs text-muted-foreground sm:grid`}
          >
            <span>Applicant</span>
            <span>Submitted</span>
            <span>Status</span>
            <span>Prev. employed</span>
            <span>Reviewed by</span>
          </div>

          <ul className="divide-y">
            {applicants.map((a) => (
              <li key={a.applicationId} className={`${ROW_GRID} px-5 py-3`}>
                <div className="col-span-2 flex min-w-0 items-center gap-3 sm:col-span-1">
                  <div
                    className="flex size-9 shrink-0 items-center justify-center rounded-full bg-blue-100 text-xs font-semibold text-blue-700 dark:bg-blue-500/15 dark:text-blue-300"
                    aria-hidden="true"
                  >
                    {getInitials(a.fullName)}
                  </div>
                  <div className="min-w-0">
                    <p className="truncate text-sm font-medium">{a.fullName}</p>
                    <p className="truncate text-xs text-muted-foreground">{a.email}</p>
                  </div>
                </div>

                <p className="text-sm text-muted-foreground">{formatDate(a.submittedAt)}</p>
                <div>
                  <ApplicationStatusBadge status={a.status} />
                </div>
                <p className="text-sm">
                  <span className="text-xs text-muted-foreground sm:hidden">Prev. employed: </span>
                  {a.previouslyEmployed ? "Yes" : "No"}
                </p>
                <p className="text-sm text-muted-foreground">
                  <span className="text-xs sm:hidden">Reviewed by: </span>
                  {a.reviewedBy ?? "Not yet"}
                </p>
              </li>
            ))}
          </ul>

          {data.totalPages > 1 && (
            <div className="flex items-center justify-between border-t px-5 py-3 text-sm">
              <span className="text-muted-foreground">
                Page {data.page + 1} of {data.totalPages} · {data.totalElements} applicants
              </span>
              <div className="flex gap-2">
                <button
                  type="button"
                  onClick={() => setPage((p) => Math.max(0, p - 1))}
                  disabled={page === 0}
                  className="cursor-pointer rounded-md border px-3 py-1 hover:bg-hover disabled:cursor-not-allowed disabled:opacity-50"
                >
                  Previous
                </button>
                <button
                  type="button"
                  onClick={() => setPage((p) => p + 1)}
                  disabled={page + 1 >= data.totalPages}
                  className="cursor-pointer rounded-md border px-3 py-1 hover:bg-hover disabled:cursor-not-allowed disabled:opacity-50"
                >
                  Next
                </button>
              </div>
            </div>
          )}
        </div>
      )}
    </section>
  );
}

export default JobPostingApplicantsContent;
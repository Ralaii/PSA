import { CircleDot, UserCheck, CalendarClock, Users } from "lucide-react";
import Card from "@/components/ui/Card";
import InfoStat from "@/components/layout/InfoStat";
import ExpandableText from "@/components/ui/ExpandableText";
import { formatDate, getInitials } from "@/utils/format";
import { STATUS_LABEL, STATUS_STYLES } from "@/config/projectStatus";

function StatusBadge({ status }) {
  return (
    <span
      className={`rounded-full px-2.5 py-0.5 text-xs font-medium ${STATUS_STYLES[status] ?? ""}`}
    >
      {STATUS_LABEL[status] ?? status}
    </span>
  );
}

function JobPostingHeaderSection({ job }) {
  const applicantCount = job.applicantCount ?? 0;

  return (
    <Card>
      <div className="flex flex-col gap-4 p-5 sm:flex-row sm:items-center sm:justify-between">
        <div className="flex min-w-0 items-center gap-4">
          <div
            className="flex size-16 shrink-0 items-center justify-center rounded-full bg-blue-600/10 text-xl font-semibold text-blue-600 dark:bg-blue-400/10 dark:text-blue-400"
            aria-hidden="true"
          >
            {getInitials(job.title)}
          </div>

          <div className="min-w-0">
            <h1 className="truncate text-lg font-semibold text-zinc-900 dark:text-zinc-100">
              {job.title}
            </h1>
            <div className="mt-1 flex flex-wrap items-center gap-2">
              <StatusBadge status={job.status} />
              {(job.position?.name || job.branch?.name) && (
                <span className="text-sm text-zinc-500 dark:text-zinc-400">
                  {[job.position?.name, job.branch?.name].filter(Boolean).join(" · ")}
                </span>
              )}
            </div>
          </div>
        </div>

        <p className="text-sm text-zinc-500 dark:text-zinc-400">
          {job.postedAt ? (
            <>
              Posted on{" "}
              <span className="font-medium text-zinc-900 dark:text-zinc-100">
                {formatDate(job.postedAt)}
              </span>
            </>
          ) : (
            "Not posted yet"
          )}
        </p>
      </div>

      <div className="grid grid-cols-1 divide-y divide-zinc-200 border-t border-zinc-200 sm:grid-cols-2 sm:divide-x sm:divide-y-0 lg:grid-cols-4 dark:divide-zinc-800 dark:border-zinc-800">
        <InfoStat
          icon={CircleDot}
          label="Posting status"
          value={STATUS_LABEL[job.status] ?? job.status}
        />
        <InfoStat
          icon={UserCheck}
          label="Slots"
          value={`${job.filledSlots} of ${job.slots} filled`}
        />
        <InfoStat icon={CalendarClock} label="Closes on" value={formatDate(job.closesAt)} />
        <InfoStat
          icon={Users}
          label="Applicants"
          value={`${applicantCount} ${applicantCount === 1 ? "applicant" : "applicants"}`}
        />
      </div>

      {job.requirements && (
        <div className="border-t border-zinc-200 px-5 py-4 dark:border-zinc-800">
          <p className="text-xs text-zinc-500 dark:text-zinc-400">Requirements</p>
          <ExpandableText key={job.id} text={job.requirements} />
        </div>
      )}
    </Card>
  );
}

export default JobPostingHeaderSection;
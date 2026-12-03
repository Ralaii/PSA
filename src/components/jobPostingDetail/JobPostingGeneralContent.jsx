import { formatDate } from "@/utils/format";

function Field({ label, children, className = "" }) {
  return (
    <div className={`border-b pb-3 ${className}`}>
      <dt className="text-xs text-muted-foreground">{label}</dt>
      <dd className="mt-1 text-sm font-medium">{children || "—"}</dd>
    </div>
  );
}

function JobPostingGeneralContent({ job }) {
  return (
    <section className="rounded-xl border bg-card text-card-foreground">
      <h2 className="border-b px-5 py-4 text-base font-semibold">
        Job Posting Information
      </h2>

      <dl className="grid grid-cols-1 gap-x-12 gap-y-5 p-5 md:grid-cols-2">
        <Field label="Position">{job.position?.name}</Field>
        <Field label="Branch">{job.branch?.name}</Field>
        <Field label="Start Date">{formatDate(job.startsAt)}</Field>
        <Field label="Closing Date">{formatDate(job.closesAt)}</Field>
        <Field label="Posted On">{job.postedAt ? formatDate(job.postedAt) : null}</Field>
        <Field label="Posted By">{job.postedBy?.username}</Field>
      </dl>
    </section>
  );
}

export default JobPostingGeneralContent;
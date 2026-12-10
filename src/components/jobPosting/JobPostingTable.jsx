import { formatDate } from "@/utils/format";
import CellLink from "../ui/CellLink";
import { POSTING_BADGE } from "@/config/job/jobPostingStatus";
import { TableSkeleton } from "@/components/skeleton/shared/TableSkeleton";

const th =
  "px-4 py-3 text-left text-xs font-semibold uppercase tracking-wide text-zinc-600 dark:text-zinc-400";

function PostingStatusBadge({ status }) {
  return (
    <span
      className={`inline-block rounded-full px-2 py-0.5 text-xs font-medium ${POSTING_BADGE[status] ?? ""}`}
    >
      {status.charAt(0) + status.slice(1).toLowerCase()}
    </span>
  );
}

function JobPostingTable({ postings, isPending, isError, dimmed }) {
  if (isError) {
    return (
      <p className="py-10 text-center text-sm text-red-500">
        Failed to load job postings.
      </p>
    );
  }

  if (isPending) {
    return (
      <TableSkeleton
        label="Loading job postings…"
        headers={[
          { label: "Title", cell: "two" },
          "Branch",
          { label: "Slots", cell: "num" },
          { label: "Status", cell: "badge" },
          "Posted By",
          { label: "Posted", className: "whitespace-nowrap" },
          { label: "Closes", className: "whitespace-nowrap" },
        ]}
        tableClassName="w-full min-w-[820px] text-left text-sm"
        className="overflow-x-auto rounded-lg border border-zinc-200 bg-white shadow-sm dark:border-zinc-800 dark:bg-zinc-900"
        theadClassName="border-b border-zinc-200 bg-zinc-50 dark:border-zinc-700 dark:bg-zinc-800"
        thClassName={th}
      />
    );
  }

  if (postings.length === 0) {
    return (
      <p className="py-10 text-center text-sm text-zinc-500">
        No job postings found.
      </p>
    );
  }

  return (
    <div
      className={`overflow-x-auto rounded-lg border border-zinc-200 bg-white shadow-sm dark:border-zinc-800 dark:bg-zinc-900 ${
        dimmed ? "opacity-60" : ""
      }`}
    >
      <table className="w-full min-w-[820px] text-left text-sm">
        <thead className="border-b border-zinc-200 bg-zinc-50 text-xs uppercase tracking-wide text-muted-foreground dark:border-zinc-700 dark:bg-zinc-800">
          <tr>
            <th className={th}>Title</th>
            <th className={th}>Branch</th>
            <th className={th}>Slots</th>
            <th className={th}>Status</th>
            <th className={th}>Posted By</th>
            <th className={`${th} whitespace-nowrap`}>Posted</th>
            <th className={`${th} whitespace-nowrap`}>Closes</th>
          </tr>
        </thead>
        <tbody className="divide-y divide-zinc-200 dark:divide-zinc-800">
          {postings.map((p) => {
            const to = `/job-postings/${p.id}`;
            return (
              <tr key={p.id} className="transition-colors hover:bg-hover">
                <td className="p-0">
                  <CellLink to={to} focusable>
                    <span className="font-medium">{p.title}</span>
                    <span className="line-clamp-1 block text-xs text-muted-foreground">
                      {p.position}
                    </span>
                  </CellLink>
                </td>

                <td className="p-0">
                  <CellLink to={to}>{p.branch}</CellLink>
                </td>

                <td className="whitespace-nowrap p-0">
                  <CellLink to={to}>{p.slots}</CellLink>
                </td>

                <td className="p-0">
                  <CellLink to={to}>
                    <PostingStatusBadge status={p.status} />
                  </CellLink>
                </td>

                <td className="p-0">
                  <CellLink to={to}>{p.mine ? "You" : p.postedBy}</CellLink>
                </td>

                <td className="whitespace-nowrap p-0">
                  <CellLink to={to}>{formatDate(p.postedAt)}</CellLink>
                </td>

                <td className="whitespace-nowrap p-0">
                  <CellLink to={to}>{formatDate(p.closesAt)}</CellLink>
                </td>
              </tr>
            );
          })}
        </tbody>
      </table>
    </div>
  );
}

export default JobPostingTable;
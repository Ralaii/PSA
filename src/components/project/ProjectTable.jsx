import StatusBadge from "@/components/project/StatusBadge";
import { formatDate } from "@/utils/format";
import CellLink from "../ui/CellLink";

const th =
  "px-4 py-3 text-left text-xs font-semibold uppercase tracking-wide text-zinc-600 dark:text-zinc-400";

function ProjectTable({ projects, dimmed }) {
  if (projects.length === 0) {
    return (
      <p className="py-10 text-center text-sm text-zinc-500">
        No projects found.
      </p>
    );
  }

  return (
    <div
      className={`overflow-x-auto rounded-lg border border-zinc-200 bg-white shadow-sm dark:border-zinc-800 dark:bg-zinc-900 ${
        dimmed ? "opacity-60" : ""
      }`}
    >
      <table className="w-full min-w-[640px] text-left text-sm">
        <thead className="border-b border-zinc-200 bg-zinc-50 text-xs uppercase tracking-wide text-muted-foreground dark:border-zinc-700 dark:bg-zinc-800">
          <tr>
            <th className={`${th} whitespace-nowrap`}>Project No.</th>
            <th className={th}>Name</th>
            <th className={th}>Status</th>
            <th className={`${th} whitespace-nowrap`}>Start Date</th>
            <th className={`${th} whitespace-nowrap`}>End Date</th>
          </tr>
        </thead>
        <tbody className="divide-y divide-zinc-200 dark:divide-zinc-800">
          {projects.map((p) => {
            const to = `/project/${p.id}`;
            return (
              <tr
                key={p.id}
                className="transition-colors hover:bg-muted/40"
              >
                <td className="whitespace-nowrap p-0">
                  <CellLink
                    to={to}
                    className="font-mono text-xs text-muted-foreground"
                  >
                    {p.projectNumber}
                  </CellLink>
                </td>

                <td className="p-0">
                  <CellLink to={to} focusable>
                    <span className="font-medium">{p.name}</span>
                    {p.description && (
                      <span className="line-clamp-1 block text-xs text-muted-foreground">
                        {p.description}
                      </span>
                    )}
                  </CellLink>
                </td>

                <td className="p-0">
                  <CellLink to={to}>
                    <StatusBadge status={p.status} />
                  </CellLink>
                </td>

                <td className="whitespace-nowrap p-0">
                  <CellLink to={to}>{formatDate(p.startDate)}</CellLink>
                </td>
                <td className="whitespace-nowrap p-0">
                  <CellLink to={to}>{formatDate(p.endDate)}</CellLink>
                </td>
              </tr>
            );
          })}
        </tbody>
      </table>
    </div>
  );
}

export default ProjectTable;
import { useLocation } from "react-router";
import { FolderKanban, Plus, SearchX } from "lucide-react";
import StatusBadge from "@/components/project/StatusBadge";
import { formatDate } from "@/utils/format";
import { describeTimeline, getTimeline } from "@/utils/project";
import CellLink from "../ui/CellLink";
import { TableSkeleton } from "@/components/skeleton/shared/TableSkeleton";
import EmptyState, { EmptyStateButton } from "@/components/ui/EmptyState";

const HEADERS = ["Project No.", "Name", "Status", "Start Date", "Target End"];

const th =
  "whitespace-nowrap px-4 py-3 text-left text-xs font-semibold uppercase tracking-wide text-zinc-500 dark:text-zinc-400";
const cell = "text-sm text-zinc-600 dark:text-zinc-300";

function ProjectEmpty({ query, statusLabel, onAddProject }) {
  if (query) {
    const scope = statusLabel ? " under " + statusLabel : "";
    return (
      <EmptyState
        bordered
        icon={SearchX}
        title="No matching projects"
        body={`Nothing matches “${query}”${scope}. Try a different name or project number.`}
      />
    );
  }
  if (statusLabel) {
    return (
      <EmptyState
        bordered
        icon={FolderKanban}
        title={`No ${statusLabel.toLowerCase()} projects`}
        body="Projects will show up here once they move to this status."
      />
    );
  }
  return (
    <EmptyState
      bordered
      icon={FolderKanban}
      title="No projects yet"
      body="Create a project to start assigning employees to it."
      action={<EmptyStateButton icon={Plus} label="Add New Project" onClick={onAddProject} />}
    />
  );
}

function EndDateCell({ project }) {
  if (!project.endDate) {
    return <span className="text-zinc-400 dark:text-zinc-500">No end date</span>;
  }
  const t = getTimeline(project);
  return (
    <>
      <span className="block">{formatDate(project.endDate)}</span>
      {t?.overdue && (
        <span className="block text-xs font-medium text-red-600 dark:text-red-400">
          {describeTimeline(t)}
        </span>
      )}
    </>
  );
}

function ProjectTable({ projects, dimmed, isPending, isError, query, statusLabel, onAddProject }) {
  const { search } = useLocation();

  if (isPending) {
    return (
      <TableSkeleton
        label="Loading projects…"
        thClassName={th}
        headers={[{ label: "Project No.", cell: "mono" }, "Name", { label: "Status", cell: "badge" }, "Start Date", "Target End"]}
      />
    );
  }
  if (isError) {
    return (
      <p className="py-10 text-center text-sm text-red-500">
        Failed to load projects. Check your connection and try again.
      </p>
    );
  }
  if (projects.length === 0) {
    return <ProjectEmpty query={query} statusLabel={statusLabel} onAddProject={onAddProject} />;
  }

  return (
    <div
      className={`overflow-x-auto rounded-xl border border-zinc-200 bg-white transition-opacity dark:border-zinc-800 dark:bg-zinc-900 ${
        dimmed ? "opacity-60" : ""
      }`}
    >
      <table className="w-full min-w-[640px] text-left text-sm">
        <thead className="border-b border-zinc-200 dark:border-zinc-800">
          <tr>
            {HEADERS.map((h) => (
              <th key={h} className={th}>{h}</th>
            ))}
          </tr>
        </thead>
        <tbody className="divide-y divide-zinc-200 dark:divide-zinc-800">
          {projects.map((p) => {
            // Keep the list's filters in the URL so "Back to projects" returns to them.
            const to = `/project/${p.id}${search}`;
            return (
              <tr key={p.id} className="transition-colors hover:bg-hover dark:hover:bg-zinc-800/50">
                <td className="whitespace-nowrap p-0">
                  <CellLink to={to} className={`${cell} font-mono text-xs`}>
                    {p.projectNumber}
                  </CellLink>
                </td>

                <td className="p-0">
                  <CellLink
                    to={to}
                    focusable
                    className="text-sm font-medium text-zinc-900 dark:text-zinc-100"
                  >
                    {p.name}
                  </CellLink>
                </td>

                <td className="p-0">
                  <CellLink to={to}>
                    <StatusBadge status={p.status} />
                  </CellLink>
                </td>

                <td className="whitespace-nowrap p-0">
                  <CellLink to={to} className={cell}>{formatDate(p.startDate)}</CellLink>
                </td>

                <td className="whitespace-nowrap p-0">
                  <CellLink to={to} className={cell}>
                    <EndDateCell project={p} />
                  </CellLink>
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

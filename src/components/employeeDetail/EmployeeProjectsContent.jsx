import { Link } from "react-router";
import { FolderKanban } from "lucide-react";
import Panel from "../ui/Panel";
import EmptyState from "../ui/EmptyState";
import StatusBadge from "../project/StatusBadge";
import { formatDate } from "@/utils/format";
import { isFormerMember } from "@/utils/project";

const formatPeriod = (start, end) =>
  `${formatDate(start)} – ${end ? formatDate(end) : "Present"}`;

function ProjectTile({ project, past }) {
  return (
    <li
      className={`group relative flex flex-col rounded-xl border border-zinc-200 p-4 transition-colors hover:border-blue-300 hover:bg-zinc-50 dark:border-zinc-800 dark:hover:border-blue-500/40 dark:hover:bg-zinc-800/40 ${
        past ? "opacity-75" : ""
      }`}
    >
      <div className="flex items-center justify-between gap-3">
        <StatusBadge status={project.projectStatus} />
        {project.projectProjectNum && (
          <span className="font-mono text-xs text-zinc-500 dark:text-zinc-400">
            {project.projectProjectNum}
          </span>
        )}
      </div>

      <h3 className="mt-3 text-sm font-semibold text-zinc-900 dark:text-zinc-100">
        {project.projectId ? (
          <Link
            to={`/project/${project.projectId}`}
            className="after:absolute after:inset-0 after:content-[''] group-hover:underline"
          >
            {project.projectName}
          </Link>
        ) : (
          project.projectName
        )}
      </h3>

      {project.projectDescription && (
        <p className="mt-1.5 line-clamp-2 text-sm text-zinc-500 dark:text-zinc-400">
          {project.projectDescription}
        </p>
      )}

      <div className="min-h-4 flex-1" aria-hidden="true" />
      <dl className="grid grid-cols-2 gap-3 border-t border-zinc-100 pt-3 text-xs dark:border-zinc-800">
        <div className="min-w-0">
          <dt className="text-zinc-500 dark:text-zinc-400">Role</dt>
          <dd className="truncate font-medium text-zinc-900 dark:text-zinc-100">
            {project.projectPosition || "—"}
          </dd>
        </div>
        <div className="min-w-0">
          <dt className="text-zinc-500 dark:text-zinc-400">Assigned</dt>
          <dd className="truncate font-medium text-zinc-900 dark:text-zinc-100">
            {formatPeriod(project.startDate, project.endDate)}
          </dd>
        </div>
      </dl>
    </li>
  );
}

function TileGroup({ title, projects, past = false }) {
  if (projects.length === 0) return null;
  return (
    <div>
      <h3 className="mb-3 text-xs font-semibold uppercase tracking-wide text-zinc-500 dark:text-zinc-400">
        {title} <span className="tabular-nums">({projects.length})</span>
      </h3>
      <ul className="grid grid-cols-1 gap-4 md:grid-cols-2">
        {projects.map((p) => (
          <ProjectTile key={`${p.projectId}-${p.startDate}`} project={p} past={past} />
        ))}
      </ul>
    </div>
  );
}

function EmployeeProjectsContent({ projects }) {
  const current = projects.filter((p) => !isFormerMember(p));
  const past = projects.filter((p) => isFormerMember(p));

  return (
    <Panel title="Assigned Projects" flush>
      {projects.length === 0 ? (
        <EmptyState
          icon={FolderKanban}
          title="No projects yet"
          body="Assign this employee from a project's Team Members tab."
        />
      ) : (
        <div className="space-y-6 p-5">
          <TileGroup title="Current" projects={current} />
          <TileGroup title="Past" projects={past} past />
        </div>
      )}
    </Panel>
  );
}

export default EmployeeProjectsContent;

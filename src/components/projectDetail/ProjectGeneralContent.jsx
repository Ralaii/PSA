import { ArrowRight, UserPlus } from "lucide-react";
import ExpandableText from "@/components/ui/ExpandableText";
import Panel from "@/components/ui/Panel";
import { formatDate, getInitials } from "@/utils/format";
import { describeTimeline, getTimeline } from "@/utils/project";

const PREVIEW_COUNT = 5;

function TimelinePanel({ project }) {
  const t = getTimeline(project);
  const barColor = (() => {
    if (t?.overdue) return "bg-red-500";
    if (t?.closed) return "bg-emerald-500";
    return "bg-blue-600 dark:bg-blue-500";
  })();

  return (
    <Panel title="Timeline">
      <p
        className={`text-sm font-medium ${
          t?.overdue ? "text-red-600 dark:text-red-400" : "text-zinc-900 dark:text-zinc-100"
        }`}
      >
        {describeTimeline(t)}
      </p>

      {t?.percent != null && (
        <div
          className="mt-3 h-2 overflow-hidden rounded-full bg-zinc-200 dark:bg-zinc-800"
          role="progressbar"
          aria-label="Time elapsed"
          aria-valuenow={t.percent}
          aria-valuemin={0}
          aria-valuemax={100}
        >
          <div className={`h-full rounded-full ${barColor}`} style={{ width: `${t.percent}%` }} />
        </div>
      )}

      <div className="mt-3 flex justify-between gap-4 text-xs text-zinc-500 dark:text-zinc-400">
        <span>
          <span className="block">Start</span>
          <span className="font-medium text-zinc-900 dark:text-zinc-100">
            {formatDate(project.startDate)}
          </span>
        </span>
        <span className="text-right">
          <span className="block">Target end</span>
          <span className="font-medium text-zinc-900 dark:text-zinc-100">
            {project.endDate ? formatDate(project.endDate) : "Not set"}
          </span>
        </span>
      </div>
    </Panel>
  );
}

function TeamPreviewPanel({ members, onViewTeam, onAddMember }) {
  const shown = members.slice(0, PREVIEW_COUNT);
  const more = members.length - shown.length;

  return (
    <Panel
      title="Current team"
      action={
        members.length > 0 && (
          <button
            type="button"
            onClick={onViewTeam}
            className="inline-flex cursor-pointer items-center gap-1 text-xs font-medium text-blue-600 hover:underline dark:text-blue-400"
          >
            View all
            <ArrowRight className="size-3.5" aria-hidden="true" />
          </button>
        )
      }
    >
      {members.length === 0 ? (
        <div className="text-center">
          <p className="text-sm text-zinc-500 dark:text-zinc-400">No one is assigned yet.</p>
          <button
            type="button"
            onClick={onAddMember}
            className="mt-3 inline-flex cursor-pointer items-center gap-1.5 rounded-lg border border-zinc-300 px-3 py-1.5 text-xs font-medium text-zinc-700 transition hover:bg-zinc-100 dark:border-zinc-700 dark:text-zinc-200 dark:hover:bg-zinc-800"
          >
            <UserPlus className="size-3.5" aria-hidden="true" />
            Add Member
          </button>
        </div>
      ) : (
        <ul className="space-y-3">
          {shown.map((m) => (
            <li key={m.assignmentId} className="flex items-center gap-3">
              <div
                className="flex size-8 shrink-0 items-center justify-center rounded-full bg-blue-100 text-[11px] font-semibold text-blue-700 dark:bg-blue-500/15 dark:text-blue-300"
                aria-hidden="true"
              >
                {getInitials(m.name)}
              </div>
              <div className="min-w-0">
                <p className="truncate text-sm font-medium text-zinc-900 dark:text-zinc-100">{m.name}</p>
                {m.projectPosition && (
                  <p className="truncate text-xs text-zinc-500 dark:text-zinc-400">{m.projectPosition}</p>
                )}
              </div>
            </li>
          ))}
          {more > 0 && (
            <li className="text-xs text-zinc-500 dark:text-zinc-400">+{more} more</li>
          )}
        </ul>
      )}
    </Panel>
  );
}

function ProjectGeneralContent({ project, currentMembers, onViewTeam, onAddMember }) {
  return (
    <div className="grid grid-cols-1 gap-4 lg:grid-cols-3">
      <Panel title="About this project" className="lg:col-span-2 lg:row-span-2">
        {project.description ? (
          <ExpandableText key={project.id} text={project.description} />
        ) : (
          <p className="text-sm text-zinc-500 dark:text-zinc-400">No description yet.</p>
        )}
      </Panel>

      <TimelinePanel project={project} />

      <TeamPreviewPanel
        members={currentMembers}
        onViewTeam={onViewTeam}
        onAddMember={onAddMember}
      />
    </div>
  );
}

export default ProjectGeneralContent;

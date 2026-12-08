import { CalendarCheck, CalendarDays, Hourglass, Users } from "lucide-react";
import Card from "@/components/ui/Card";
import InfoStat from "@/components/layout/InfoStat";
import StatusBadge, { OverdueBadge } from "../project/StatusBadge";
import { formatDate, getInitials } from "@/utils/format";
import { describeTimeline, getTimeline } from "@/utils/project";

function ProjectHeaderSection({ project, memberCount }) {
  const timeline = getTimeline(project);

  return (
    <Card>
      <div className="flex min-w-0 items-center gap-4 p-5">
        <div
          className="flex size-14 shrink-0 items-center justify-center rounded-xl bg-blue-600/10 text-lg font-semibold text-blue-600 dark:bg-blue-400/10 dark:text-blue-400"
          aria-hidden="true"
        >
          {getInitials(project.name)}
        </div>

        <div className="min-w-0">
          <p className="font-mono text-xs text-zinc-500 dark:text-zinc-400">
            {project.projectNumber}
          </p>
          <h1 className="truncate text-xl font-semibold text-zinc-900 dark:text-zinc-100">
            {project.name}
          </h1>
          <div className="mt-1.5 flex flex-wrap items-center gap-2">
            <StatusBadge status={project.status} />
            {timeline?.overdue && <OverdueBadge />}
          </div>
        </div>
      </div>

      <div className="grid grid-cols-1 divide-y divide-zinc-200 border-t border-zinc-200 sm:grid-cols-2 sm:divide-x sm:divide-y-0 lg:grid-cols-4 dark:divide-zinc-800 dark:border-zinc-800">
        <InfoStat icon={CalendarDays} label="Start date" value={formatDate(project.startDate)} />
        <InfoStat
          icon={CalendarCheck}
          label="Target end date"
          value={project.endDate ? formatDate(project.endDate) : "No end date"}
        />
        <InfoStat icon={Hourglass} label="Schedule" value={describeTimeline(timeline)} />
        <InfoStat
          icon={Users}
          label="Team members"
          value={`${memberCount} ${memberCount === 1 ? "member" : "members"}`}
        />
      </div>
    </Card>
  );
}

export default ProjectHeaderSection;

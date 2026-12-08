import { useState } from "react";
import { Link } from "react-router";
import { UserPlus, Users } from "lucide-react";
import { Tabs, TabsList, TabsTrigger } from "@/components/ui/tabs";
import { formatDate, getInitials } from "@/utils/format";
import { isFormerMember } from "@/utils/project";

const FILTERS = [
  { value: "current", label: "Current" },
  { value: "former", label: "Former" },
  { value: "all", label: "All" },
];

const EMPTY_TEXT = {
  current: "No one is currently assigned to this project.",
  former: "No former team members.",
  all: "No team members assigned yet.",
};

function dateRange(member) {
  const start = formatDate(member.startDate);
  const end = member.endDate ? formatDate(member.endDate) : "Present";
  return `${start} – ${end}`;
}

function MemberRow({ member }) {
  const former = isFormerMember(member);
  return (
    <li>
      <Link
        to={`/employee/${member.employeeId}`}
        className="flex items-center gap-3 px-5 py-3 transition-colors hover:bg-zinc-50 focus-visible:bg-zinc-50 focus-visible:outline-none dark:hover:bg-zinc-800/50 dark:focus-visible:bg-zinc-800/50"
      >
        <div
          className={`flex size-9 shrink-0 items-center justify-center rounded-full text-xs font-semibold ${
            former
              ? "bg-zinc-100 text-zinc-500 dark:bg-zinc-800 dark:text-zinc-400"
              : "bg-blue-100 text-blue-700 dark:bg-blue-500/15 dark:text-blue-300"
          }`}
          aria-hidden="true"
        >
          {getInitials(member.name)}
        </div>

        <div className="min-w-0 flex-1">
          <p
            className={`truncate text-sm font-medium ${
              former ? "text-zinc-500 dark:text-zinc-400" : "text-zinc-900 dark:text-zinc-100"
            }`}
          >
            {member.name}
          </p>
          <p className="truncate text-xs text-zinc-500 dark:text-zinc-400">
            <span className="font-mono">{member.projectEmployeeNum}</span> · {dateRange(member)}
          </p>
        </div>

        {former && (
          <span className="hidden shrink-0 text-xs text-zinc-400 sm:inline dark:text-zinc-500">
            Former
          </span>
        )}
        {member.projectPosition && (
          <span className="shrink-0 rounded-full border border-zinc-200 bg-zinc-50 px-2 py-0.5 text-xs font-medium text-zinc-600 dark:border-zinc-700 dark:bg-zinc-800 dark:text-zinc-300">
            {member.projectPosition}
          </span>
        )}
      </Link>
    </li>
  );
}

function ProjectTeamContent({ members, onAddMember }) {
  const [filter, setFilter] = useState("current");

  const former = members.filter((m) => isFormerMember(m));
  const current = members.filter((m) => !isFormerMember(m));
  const groups = { current, former, all: members };
  const visible = groups[filter];

  return (
    <section className="rounded-xl border border-zinc-200 bg-white dark:border-zinc-800 dark:bg-zinc-900">
      <div className="flex flex-wrap items-center justify-between gap-3 border-b border-zinc-200 px-5 py-3 dark:border-zinc-800">
        <h2 className="text-sm font-semibold text-zinc-900 dark:text-zinc-100">Team Members</h2>

        <Tabs value={filter} onValueChange={setFilter}>
          <TabsList>
            {FILTERS.map((f) => (
              <TabsTrigger key={f.value} value={f.value} className="cursor-pointer gap-1.5 px-2.5">
                {f.label}
                <span className="text-xs tabular-nums text-zinc-400 dark:text-zinc-500">
                  {groups[f.value].length}
                </span>
              </TabsTrigger>
            ))}
          </TabsList>
        </Tabs>
      </div>

      {visible.length === 0 ? (
        <div className="flex flex-col items-center px-6 py-12 text-center">
          <div className="flex size-11 items-center justify-center rounded-full bg-zinc-100 text-zinc-500 dark:bg-zinc-800 dark:text-zinc-400">
            <Users className="size-5" aria-hidden="true" />
          </div>
          <p className="mt-3 text-sm text-zinc-500 dark:text-zinc-400">{EMPTY_TEXT[filter]}</p>
          {filter !== "former" && (
            <button
              type="button"
              onClick={onAddMember}
              className="mt-4 inline-flex cursor-pointer items-center gap-1.5 rounded-lg bg-blue-600 px-3.5 py-2 text-xs font-semibold text-white transition-colors hover:bg-blue-700"
            >
              <UserPlus className="size-4" aria-hidden="true" />
              Add Member
            </button>
          )}
        </div>
      ) : (
        <ul className="divide-y divide-zinc-200 dark:divide-zinc-800">
          {visible.map((member) => (
            <MemberRow key={member.assignmentId} member={member} />
          ))}
        </ul>
      )}
    </section>
  );
}

export default ProjectTeamContent;

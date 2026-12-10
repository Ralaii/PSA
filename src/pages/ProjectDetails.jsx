import { useState } from "react";
import { Link, useParams, useSearchParams } from "react-router";
import { BsArrowLeft } from "react-icons/bs";
import ProjectDetailToolbar from "../components/projectDetail/ProjectDetailToolbar";
import ProjectHeaderSection from "../components/projectDetail/ProjectHeaderSection";
import ProjectGeneralContent from "../components/projectDetail/ProjectGeneralContent";
import ProjectTeamContent from "../components/projectDetail/ProjectTeamContent";
import AddProjectMemberModal from "../components/projectDetail/AddProjectMemberModal";
import RemoveProjectMemberModal from "../components/projectDetail/RemoveProjectMemberModal";
import EditProjectDetailsModal from "../components/projectDetail/EditProjectDetailsModal";
import SurveyContactListDialog from "../components/projectDetail/SurveyContactListDialog";
import { Tabs, TabsList, TabsTrigger, TabsContent } from "@/components/ui/tabs";
import { useProject } from "@/hooks/useProject";
import { isFormerMember } from "@/utils/project";
import { DetailPageSkeleton } from "@/components/skeleton/shared/DetailPageSkeleton";

// "general" is kept as the URL value so existing ?tab= links still work.
const TAB_VALUES = new Set(["general", "team"]);

const triggerClass = [
  "h-auto flex-none gap-2 px-3 py-3.5 focus-visible:ring-inset",
  "group-data-horizontal/tabs:after:bottom-0 after:bg-blue-600 dark:after:bg-zinc-200",
  "data-active:text-blue-600 dark:data-active:text-zinc-100 cursor-pointer",
].join(" ");

function ProjectLoadError() {
  return (
    <div className="mx-4 mt-10 flex flex-col items-center rounded-xl border border-zinc-200 bg-white px-6 py-12 text-center dark:border-zinc-800 dark:bg-zinc-900">
      <p className="text-sm font-semibold text-zinc-900 dark:text-zinc-100">
        This project couldn't be loaded
      </p>
      <p className="mt-1 text-sm text-zinc-500 dark:text-zinc-400">
        It may have been removed, or the server is unreachable.
      </p>
      <Link
        to="/project"
        className="mt-4 inline-flex items-center gap-1.5 text-sm font-medium text-blue-600 hover:underline dark:text-blue-400"
      >
        <BsArrowLeft aria-hidden="true" />
        Back to projects
      </Link>
    </div>
  );
}

function ProjectDetails() {
  const [addOpen, setAddOpen] = useState(false);
  const [removeOpen, setRemoveOpen] = useState(false);
  const [editOpen, setEditOpen] = useState(false);
  const [contactsOpen, setContactsOpen] = useState(false);

  const { id } = useParams();
  const { data: project, isPending, isError } = useProject(id);

  const [searchParams, setSearchParams] = useSearchParams();
  const requestedTab = searchParams.get("tab");
  const activeTab = TAB_VALUES.has(requestedTab) ? requestedTab : "general";

  const handleTabChange = (value) => {
    setSearchParams(
      (prev) => {
        const next = new URLSearchParams(prev);
        next.set("tab", value);
        return next;
      },
      { replace: true }
    );
  };

  if (isPending) return <DetailPageSkeleton label="Loading project…" actions={4} />;
  if (isError) return <ProjectLoadError />;

  const members = project.members ?? [];
  const currentMembers = members.filter((m) => !isFormerMember(m));
  const currentIds = new Set(currentMembers.map((m) => m.employeeId));
  const openAdd = () => setAddOpen(true);

  const tabs = [
    {
      value: "general",
      label: "Overview",
      content: (
        <ProjectGeneralContent
          project={project}
          currentMembers={currentMembers}
          onViewTeam={() => handleTabChange("team")}
          onAddMember={openAdd}
        />
      ),
    },
    {
      value: "team",
      label: "Team Members",
      count: currentMembers.length,
      content: <ProjectTeamContent members={members} onAddMember={openAdd} />,
    },
  ];

  return (
    <>
      <ProjectDetailToolbar
        onAddMember={openAdd}
        onRemoveMember={() => setRemoveOpen(true)}
        canRemoveMember={currentMembers.length > 0}
        onEdit={() => setEditOpen(true)}
        onContactList={() => setContactsOpen(true)}
      />

      <SurveyContactListDialog
        open={contactsOpen}
        onOpenChange={setContactsOpen}
        projectId={id}
        projectName={project.name}
      />

      <div className="mx-4 mt-4">
        <ProjectHeaderSection project={project} memberCount={currentMembers.length} />

        <Tabs value={activeTab} onValueChange={handleTabChange} className="mt-4">
          <TabsList
            variant="line"
            className="w-full justify-start gap-4 overflow-x-auto overflow-y-hidden border-b p-0 px-2 group-data-horizontal/tabs:h-auto [scrollbar-width:none] [&::-webkit-scrollbar]:hidden"
          >
            {tabs.map((t) => (
              <TabsTrigger key={t.value} value={t.value} className={triggerClass}>
                {t.label}
                {t.count != null && (
                  <span className="min-w-5 rounded-full bg-zinc-200 px-1.5 text-center text-xs tabular-nums leading-5 text-zinc-600 dark:bg-zinc-800 dark:text-zinc-300">
                    {t.count}
                  </span>
                )}
              </TabsTrigger>
            ))}
          </TabsList>

          {tabs.map((t) => (
            <TabsContent key={t.value} value={t.value} className="pt-4">
              {t.content}
            </TabsContent>
          ))}
        </Tabs>
      </div>

      {addOpen && (
        <AddProjectMemberModal
          projectId={project.id}
          excludeIds={currentIds}
          onClose={() => setAddOpen(false)}
        />
      )}
      {removeOpen && (
        <RemoveProjectMemberModal
          projectId={project.id}
          members={currentMembers}
          onClose={() => setRemoveOpen(false)}
        />
      )}
      {editOpen && (
        <EditProjectDetailsModal project={project} onClose={() => setEditOpen(false)} />
      )}
    </>
  );
}

export default ProjectDetails;

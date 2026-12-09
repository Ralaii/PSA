import { useCallback, useMemo, useState } from "react";
import ProjectToolbar from "@/components/project/ProjectToolbar";
import ProjectTable from "@/components/project/ProjectTable";
import AddProjectModal from "@/components/project/AddProjectModal";
import { usePagination } from "@/hooks/usePagination";
import { useProjects } from "@/hooks/useProject";
import { useQueryParams } from "@/hooks/useQueryParams";
import { useUrlSearch } from "@/hooks/useUrlSearch";
import { STATUS_LABEL, STATUS_TABS } from "@/config/projectStatus";

const PAGE_SIZE = 25;
// Status lives in the URL so it survives opening a project and coming back.
const FILTER_DEFAULTS = { q: "", status: "ALL" };
const STATUS_VALUES = new Set(STATUS_TABS.map((t) => t.value));

function Project() {
  const [addOpen, setAddOpen] = useState(false);
  const { values, set, resetKey } = useQueryParams(FILTER_DEFAULTS);
  const [page, setPage] = useState(0);
  const [searchText, setSearchText] = useUrlSearch(values.q, useCallback((v) => set("q", v), [set]));

  const status = STATUS_VALUES.has(values.status) ? values.status : "ALL";
  const q = values.q.trim();

  const { data, isPending, isError, isPlaceholderData } = useProjects({
    page,
    size: PAGE_SIZE,
    q,
    projectStatus: status === "ALL" ? undefined : status,
  });

  const projects = data?.projects?.content ?? [];

  const pager = usePagination(projects, PAGE_SIZE, {
    resetKey,
    page,
    setPage,
    serverTotal: data?.projects?.totalElements ?? 0,
  });

  const counts = useMemo(() => {
    const list = data?.counts ?? [];
    return {
      ALL: list.reduce((sum, c) => sum + c.count, 0),
      ...Object.fromEntries(list.map(({ status: s, count }) => [s, count])),
    };
  }, [data?.counts]);

  return (
    <>
      <ProjectToolbar
        status={status}
        onStatusChange={(value) => set("status", value)}
        counts={counts}
        pager={pager}
        disabled={isPlaceholderData}
        onAddProject={() => setAddOpen(true)}
        search={searchText}
        onSearch={setSearchText}
      />

      <div className="mt-5">
        <ProjectTable
          projects={projects}
          dimmed={isPlaceholderData}
          isPending={isPending}
          isError={isError}
          query={q}
          statusLabel={status === "ALL" ? null : STATUS_LABEL[status]}
          onAddProject={() => setAddOpen(true)}
        />
      </div>

      {addOpen && <AddProjectModal onClose={() => setAddOpen(false)} />}
    </>
  );
}

export default Project;

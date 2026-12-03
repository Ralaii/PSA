import { useState } from "react";
import JobPostingToolbar from "@/components/jobPosting/JobPostingToolbar";
import JobPostingTable from "@/components/jobPosting/JobPostingTable";
import { Tabs, TabsList, TabsTrigger, TabsContent } from "@/components/ui/tabs";
import { usePagination } from "@/hooks/usePagination";
import { useQueryParams } from "@/hooks/useQueryParams";
import { POSTING_TABS } from "@/config/auth/job/jobPostingStatus";
import { useJobPostings } from "@/hooks/useJobPosting";
import AddJobPostingModal from "@/components/jobPosting/AddJobPostingModal";

const PAGE_SIZE = 25;
const FILTER_DEFAULTS = { q: "" };

function JobPosting() {
  const { values, resetKey } = useQueryParams(FILTER_DEFAULTS);
  const [page, setPage] = useState(0);
  const [tab, setTab] = useState("ALL");
  const [mine, setMine] = useState(false);
  const [addOpen, setAddOpen] = useState(false);

  const { data, isPending, isError, isPlaceholderData } = useJobPostings({
    page,
    size: PAGE_SIZE,
    q: values.q.trim(),
    status: tab === "ALL" ? undefined : tab,
    mine,
  });

  const postings = data?.page?.content ?? [];

  const pager = usePagination(postings, PAGE_SIZE, {
    resetKey: `${resetKey}|${tab}|${mine}`,
    page,
    setPage,
    serverTotal: data?.page?.totalElements ?? 0,
  });

  return (
    <>
      <JobPostingToolbar
        pager={pager}
        onPrev={pager.prev}
        onNext={pager.next}
        disabled={isPlaceholderData}
        mine={mine}
        onToggleMine={() => setMine((m) => !m)}
        onAdd={() => setAddOpen(true)}
      />

      <Tabs value={tab} onValueChange={setTab} className="min-w-0 mt-5">
        <div className="overflow-x-auto pb-2 [scrollbar-width:none] [&::-webkit-scrollbar]:hidden">
          <TabsList variant="line" className="w-max min-w-full justify-start">
            {POSTING_TABS.map((t) => (
              <TabsTrigger key={t.value} value={t.value} className="flex-none px-3 cursor-pointer">
                {t.label}
                <span className="text-xs text-muted-foreground">
                  {data?.counts?.[t.value.toLowerCase()] ?? 0}
                </span>
              </TabsTrigger>
            ))}
          </TabsList>
        </div>

        {POSTING_TABS.map((t) => (
          <TabsContent key={t.value} value={t.value}>
            <JobPostingTable
              postings={postings}
              isPending={isPending}
              isError={isError}
              dimmed={isPlaceholderData}
            />
          </TabsContent>
        ))}
      </Tabs>

      {addOpen && <AddJobPostingModal onClose={() => setAddOpen(false)} />}
    </>
  );
}

export default JobPosting;
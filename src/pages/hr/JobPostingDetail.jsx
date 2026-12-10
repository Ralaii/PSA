import { useState } from "react";
import { useParams, useSearchParams } from "react-router";
import JobPostingDetailToolbar from "@/components/jobPostingDetail/JobPostingDetailToolbar";
import JobPostingGeneralContent from "@/components/jobPostingDetail/JobPostingGeneralContent";
import { Tabs, TabsList, TabsTrigger, TabsContent } from "@/components/ui/tabs";
import { useJobPosting, useChangeJobPostingStatus } from "@/hooks/useJobPosting";
import ClosePostingModal from "@/components/jobPostingDetail/ClosePostingDialog";
import JobPostingHeaderSection from "@/components/jobPostingDetail/JobPostingDetailHeaderSection";
import JobPostingDetailApplicantContent from "@/components/jobPostingDetail/JobPostingDetailApplicantContent";
import { DetailPageSkeleton } from "@/components/skeleton/shared/DetailPageSkeleton";

const TAB_VALUES = ["general", "applicants"];

const triggerClass = [
  "h-auto flex-none px-3 py-3.5 focus-visible:ring-inset",
  "group-data-horizontal/tabs:after:bottom-0 after:bg-blue-600 dark:after:bg-zinc-200",
  "data-active:text-blue-600 dark:data-active:text-zinc-100 cursor-pointer",
].join(" ");

function JobPostingDetail() {
  const [closeOpen, setCloseOpen] = useState(false);

  const { id } = useParams();
  const { data: job, isPending, isError } = useJobPosting(id);
  const changeStatus = useChangeJobPostingStatus(id);

  const [searchParams, setSearchParams] = useSearchParams();
  const requestedTab = searchParams.get("tab");
  const activeTab = TAB_VALUES.includes(requestedTab) ? requestedTab : "general";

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

  if (isPending) return <DetailPageSkeleton label="Loading job posting…" avatar="round" actions={2} />;
  if (isError) return <p className="p-4">Failed to load job posting.</p>;

  const handleChangeStatus = (status) => {
    if (status === "CLOSED") setCloseOpen(true);
    else changeStatus.mutate(status);
  };

  const tabs = [
    { value: "general", label: "General", content: <JobPostingGeneralContent job={job} /> },
    {
      value: "applicants",
      label: "Applicants",
      count: job.applicantCount,
      content: <JobPostingDetailApplicantContent job={job} />,
    },
  ];

  return (
    <>
      <JobPostingDetailToolbar
        status={job.status}
        onExport={() => {}}
        onChangeStatus={handleChangeStatus}
        onEdit={() => {}}
      />

      <div className="mx-4 mt-4">
        <JobPostingHeaderSection job={job} />

        <Tabs value={activeTab} onValueChange={handleTabChange} className="mt-4">
          <TabsList
            variant="line"
            className="w-full justify-start gap-6 overflow-x-auto overflow-y-hidden border-b p-0 px-4 group-data-horizontal/tabs:h-auto [scrollbar-width:none] [&::-webkit-scrollbar]:hidden"
          >
            {tabs.map((t) => (
              <TabsTrigger key={t.value} value={t.value} className={triggerClass}>
                <span className="relative">
                  {t.label}
                  {t.count != null && (
                    <span className="absolute -right-5 -top-2 min-w-4 rounded-full bg-blue-500 px-1 text-center text-[10px] leading-4 text-white">
                      {t.count}
                    </span>
                  )}
                </span>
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

      {closeOpen && (
        <ClosePostingModal
          title={job.title}
          isPending={changeStatus.isPending}
          onClose={() => setCloseOpen(false)}
          onConfirm={() =>
            changeStatus.mutate("CLOSED", { onSuccess: () => setCloseOpen(false) })
          }
        />
      )}
    </>
  );
}

export default JobPostingDetail;
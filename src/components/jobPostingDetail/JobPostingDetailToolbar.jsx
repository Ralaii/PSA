import { useNavigate, useLocation } from "react-router";
import { BsArrowLeft } from "react-icons/bs";
import { FileDown, Lock, Send, Pencil } from "lucide-react";
import { Toolbar, ToolButton } from "../ui/Toolbar";
import ActionButton from "../ui/ActionButton";

function JobPostingDetailToolbar({ status, onExport, onChangeStatus, onEdit }) {
  const navigate = useNavigate();
  const { search } = useLocation();

  return (
    <Toolbar
      left={
        <>
          <ToolButton
            icon={<BsArrowLeft />}
            label="Back to job postings"
            onClick={() => navigate({ pathname: "/job-postings", search })}
          />

          <span className="mx-1 h-5 w-px bg-zinc-200 dark:bg-zinc-700" />

          <ActionButton icon={FileDown} label="Export Applicants" onClick={onExport} />

          {status === "POSTED" && (
            <ActionButton icon={Lock} label="Close Posting" onClick={() => onChangeStatus("CLOSED")} />
          )}
          {status === "DRAFT" && (
            <ActionButton icon={Send} label="Post Now" onClick={() => onChangeStatus("POSTED")} />
          )}
        </>
      }
      right={
        <ActionButton
          icon={Pencil}
          label="Edit Posting"
          onClick={onEdit}
          className="mr-4"
        />
      }
    />
  );
}

export default JobPostingDetailToolbar;
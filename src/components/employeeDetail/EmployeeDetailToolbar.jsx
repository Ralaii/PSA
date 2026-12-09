import { useNavigate, useLocation } from "react-router";
import { BsArrowLeft } from "react-icons/bs";
import { FileText, FileSignature, Hash, Pencil } from "lucide-react";
import { Toolbar, ToolButton } from "../ui/Toolbar";
import ActionButton from "../ui/ActionButton";

// The detail page's own `tab` param (general, employment, …) isn't a list tab, so drop it.
function listSearch(search) {
  const params = new URLSearchParams(search);
  params.delete("tab");
  const s = params.toString();
  return s ? `?${s}` : "";
}

function EmployeeDetailToolbar({ onEdit, onPreviewCoe, onViewContract, onChangeNumber }) {
  const navigate = useNavigate();
  const { search } = useLocation();

  return (
    <Toolbar
      left={
        <>
          <ToolButton
            icon={<BsArrowLeft />}
            label="Back to employees"
            onClick={() => navigate({ pathname: "/employee", search: listSearch(search) })}
          />

          <span className="mx-1 h-5 w-px bg-zinc-200 dark:bg-zinc-700" />

          <ActionButton icon={FileText} label="Generate COE" onClick={onPreviewCoe} />
          <ActionButton icon={FileSignature} label="View Contracts" onClick={onViewContract} />
          {onChangeNumber && <ActionButton icon={Hash} label="Change Number" onClick={onChangeNumber} />}
        </>
      }
      right={
        <ActionButton
          icon={Pencil}
          label="Edit Employee Details"
          onClick={onEdit}
        />
      }
    />
  );
}

export default EmployeeDetailToolbar;
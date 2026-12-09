import { useNavigate, useLocation } from "react-router";
import { BsArrowLeft } from "react-icons/bs";
import { UserPlus, UserMinus, Pencil, Contact } from "lucide-react";
import { Toolbar, ToolButton } from "../ui/Toolbar";
import ActionButton from "../ui/ActionButton";

// The detail page's own `tab` param means nothing to the list, so leave it behind.
function listSearch(search) {
  const params = new URLSearchParams(search);
  params.delete("tab");
  const s = params.toString();
  return s ? `?${s}` : "";
}

function ProjectDetailToolbar({ onAddMember, onEdit, onRemoveMember, onContactList, canRemoveMember = true }) {
  const navigate = useNavigate();
  const { search } = useLocation();

  return (
    <Toolbar
      left={
        <>
          <ToolButton
            icon={<BsArrowLeft />}
            label="Back to projects"
            onClick={() => navigate({ pathname: "/project", search: listSearch(search) })}
          />

          <span className="mx-1 h-5 w-px bg-zinc-200 dark:bg-zinc-700" />

          <ActionButton icon={UserPlus} label="Add Member" onClick={onAddMember} />
          <ActionButton
            icon={UserMinus}
            label="Remove Member"
            onClick={onRemoveMember}
            disabled={!canRemoveMember}
          />
        </>
      }
      right={
        <>
          {onContactList && <ActionButton icon={Contact} label="Contact List" onClick={onContactList} />}
          <ActionButton icon={Pencil} label="Edit Project Details" onClick={onEdit} />
        </>
      }
    />
  );
}

export default ProjectDetailToolbar;

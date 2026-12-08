import { ArrowLeft, Save, X } from "lucide-react";
import { Toolbar, ToolButton } from "../ui/Toolbar";
import ActionButton from "../ui/ActionButton";

function EmployeeEditToolbar({
  employeeName,
  dirtyCount = 0,
  saving = false,
  onBack,
  onDiscard,
  onSave,
  title = "Edit",
  backLabel = "Back to employee",
  saveLabel = "Save changes",
  savingLabel = "Saving...",
}) {
  return (
    <Toolbar
      className="top-0 border-b"
      innerClassName="mx-auto max-w-5xl px-4"
      left={
        <>
          <ToolButton icon={<ArrowLeft className="size-5" />} label={backLabel} onClick={onBack} />
          <div className="h-6 w-px shrink-0 bg-zinc-300 dark:bg-zinc-700" aria-hidden="true" />
          <h1 className="whitespace-nowrap text-sm font-medium">
            <span className="hidden text-muted-foreground md:inline">
              Employee{employeeName ? ` / ${employeeName}` : ""} /{" "}
            </span>
            {title}
          </h1>
        </>
      }
      right={
        <>
          {dirtyCount > 0 && (
            <span className="flex items-center gap-2 whitespace-nowrap px-2 text-xs text-zinc-500" role="status">
              <span className="size-2 rounded-full bg-amber-500" aria-hidden="true" />
              <span className="hidden sm:inline">
                {dirtyCount} unsaved {dirtyCount === 1 ? "change" : "changes"}
              </span>
              <span className="sm:hidden">Unsaved</span>
            </span>
          )}
          <ActionButton icon={X} label="Discard" onClick={onDiscard} />
          <ActionButton
            icon={Save}
            label={saving ? savingLabel : saveLabel}
            onClick={saving ? undefined : onSave}
            disabled={saving}
          />
        </>
      }
    />
  );
}

export default EmployeeEditToolbar;
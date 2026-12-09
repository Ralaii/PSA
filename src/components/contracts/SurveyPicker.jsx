import { useState } from "react";
import { keepPreviousData, useQuery } from "@tanstack/react-query";
import { X } from "lucide-react";
import EntityCombobox from "@/components/ui/EntityCombobox";
import { projectService } from "@/services/projectService";
import { STATUS_LABEL } from "@/config/projectStatus";

const toItem = (p) => ({
  id: p.id,
  title: p.name,
  sub: [p.projectNumber, STATUS_LABEL[p.status] ?? p.status].filter(Boolean).join(" · "),
  name: p.name,
  projectNumber: p.projectNumber,
});

/** Projects for the dropdown: the first page when nothing is typed, otherwise matches. */
const useProjectOptions = (q) => {
  const { data, isPending } = useQuery({
    queryKey: ["projects", "picker", q],
    queryFn: () => projectService.getList({ page: 0, size: 25, q }),
    placeholderData: keepPreviousData,
    staleTime: 30_000,
  });
  return { items: (data?.projects?.content ?? []).map(toItem), isPending };
};

/**
 * The survey(s) a contract covers. `value` is [{ id, name, projectNumber }], `onChange(list)`.
 * Pick projects from the dropdown, one at a time; saving the contract adds the person to each.
 */
function SurveyPicker({ id, value = [], onChange }) {
  // remount the combobox after each pick so its input clears for the next one
  const [round, setRound] = useState(0);
  const chosen = new Set(value.map((p) => p.id));

  const add = (item) => {
    if (!item) return;
    if (!chosen.has(item.id)) {
      onChange([...value, { id: item.id, name: item.name, projectNumber: item.projectNumber }]);
    }
    setRound((r) => r + 1);
  };

  return (
    <div className="space-y-2">
      <EntityCombobox
        key={round}
        id={id}
        value={null}
        onChange={add}
        picker={{
          placeholder: value.length ? "Add another project…" : "Choose a project…",
          useSearch: useProjectOptions,
          excludeIds: chosen,
          local: false,
        }}
      />
      {value.length > 0 && (
        <ul className="flex flex-wrap gap-2">
          {value.map((p) => (
            <li key={p.id} className="flex items-center gap-1 rounded-full bg-blue-50 py-0.5 pl-3 pr-1 text-xs font-medium text-blue-700 dark:bg-blue-950/50 dark:text-blue-300">
              {p.name}
              {p.projectNumber && <span className="opacity-70">· {p.projectNumber}</span>}
              <button
                type="button"
                aria-label={`Remove ${p.name}`}
                onClick={() => onChange(value.filter((x) => x.id !== p.id))}
                className="cursor-pointer rounded-full p-0.5 hover:bg-blue-100 dark:hover:bg-blue-900"
              >
                <X className="size-3" />
              </button>
            </li>
          ))}
        </ul>
      )}
    </div>
  );
}

export default SurveyPicker;

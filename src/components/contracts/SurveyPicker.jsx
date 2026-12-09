import { useState } from "react";
import { useQuery } from "@tanstack/react-query";
import { X } from "lucide-react";
import { Input } from "@/components/ui/input";
import { useDebounced } from "@/hooks/useDebounced";
import { projectService } from "@/services/projectService";

/**
 * The survey(s) a contract covers. `value` is [{ id, name, projectNumber }], `onChange(list)`.
 * Type at least two letters to search projects.
 */
function SurveyPicker({ id, value = [], onChange }) {
  const [q, setQ] = useState("");
  const term = useDebounced(q.trim(), 250);
  const results = useQuery({
    queryKey: ["projects", "search", term, 8],
    queryFn: () => projectService.search(term, 8),
    enabled: term.length >= 2,
  });

  const chosen = new Set(value.map((p) => p.id));
  const options = (results.data ?? []).filter((p) => !chosen.has(p.id));

  const add = (p) => {
    onChange([...value, { id: p.id, name: p.name, projectNumber: p.projectNumber }]);
    setQ("");
  };

  return (
    <div className="space-y-2">
      {value.length > 0 && (
        <ul className="flex flex-wrap gap-2">
          {value.map((p) => (
            <li key={p.id} className="flex items-center gap-1 rounded-full bg-blue-50 py-0.5 pl-3 pr-1 text-xs font-medium text-blue-700 dark:bg-blue-950/50 dark:text-blue-300">
              {p.name}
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
      <Input
        id={id}
        value={q}
        onChange={(e) => setQ(e.target.value)}
        placeholder="Search projects to add…"
        autoComplete="off"
      />
      {term.length >= 2 && (
        <ul className="max-h-40 overflow-y-auto rounded-lg border border-zinc-200 dark:border-zinc-800">
          {results.isPending ? (
            <li className="px-3 py-2 text-sm text-muted-foreground">Searching…</li>
          ) : options.length === 0 ? (
            <li className="px-3 py-2 text-sm text-muted-foreground">No matching projects.</li>
          ) : (
            options.map((p) => (
              <li key={p.id}>
                <button
                  type="button"
                  onClick={() => add(p)}
                  className="flex w-full cursor-pointer items-center justify-between gap-3 px-3 py-2 text-left text-sm hover:bg-zinc-100 dark:hover:bg-zinc-800"
                >
                  <span className="truncate">{p.name}</span>
                  <span className="shrink-0 text-xs text-muted-foreground">{p.projectNumber}</span>
                </button>
              </li>
            ))
          )}
        </ul>
      )}
    </div>
  );
}

export default SurveyPicker;

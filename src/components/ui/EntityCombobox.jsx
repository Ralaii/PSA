import { useEffect, useState } from "react";
import {
  Combobox,
  ComboboxContent,
  ComboboxEmpty,
  ComboboxInput,
  ComboboxItem,
  ComboboxList,
} from "@/components/ui/combobox";

const NO_IDS = new Set();
const norm = (s) => s.toLowerCase().replace(/[^a-z0-9]/g, "");

function useDebounced(value, ms = 300) {
  const [v, setV] = useState(value);
  useEffect(() => {
    const t = setTimeout(() => setV(value), ms);
    return () => clearTimeout(t);
  }, [value, ms]);
  return v;
}

function EntityCombobox({ id, picker, value, onChange }) {
  const [q, setQ] = useState("");
  const debounced = useDebounced(q.trim());
  const { items, isPending } = picker.useSearch(debounced);

  const exclude = picker.excludeIds ?? NO_IDS;

  const typed = value && q === value.title ? "" : norm(q);
  const options = items.filter(
    (i) =>
      !exclude.has(i.id) &&
      (!picker.local || !typed || norm(i.search ?? `${i.title} ${i.sub}`).includes(typed))
  );
  const list =
    value && !options.some((o) => o.id === value.id) ? [value, ...options] : options;

  const emptyText = picker.local
    ? isPending ? "Loading…" : "No results."
    : !debounced ? "Type to search…" : isPending ? "Searching…" : "No results.";

  return (
    <Combobox
      items={list}
      filter={null}
      value={value}
      onValueChange={onChange}
      onInputValueChange={setQ}
      itemToStringLabel={(i) => i.title}
      isItemEqualToValue={(a, b) => a.id === b.id}
    >
      <ComboboxInput
        id={id}
        placeholder={picker.placeholder}
        className="h-10 w-full"
        showClear
        autoFocus
      />
      <ComboboxContent>
        <ComboboxEmpty>{emptyText}</ComboboxEmpty>
        <ComboboxList>
          {(item) => (
            <ComboboxItem key={item.id} value={item}>
              <div className="flex flex-col">
                <span className="text-sm font-medium">{item.title}</span>
                <span className="text-xs text-muted-foreground">{item.sub}</span>
              </div>
            </ComboboxItem>
          )}
        </ComboboxList>
      </ComboboxContent>
    </Combobox>
  );
}

export default EntityCombobox;
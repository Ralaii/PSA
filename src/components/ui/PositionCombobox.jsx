import { useState } from "react";
import { Plus } from "lucide-react";
import {
  Combobox,
  ComboboxContent,
  ComboboxEmpty,
  ComboboxInput,
  ComboboxItem,
  ComboboxList,
} from "@/components/ui/combobox";
import { useCreatePosition, usePositions } from "@/hooks/usePosition";

// Same rule as the backend: case and extra spaces don't make a new position.
const clean = (s) => s.trim().replace(/\s+/g, " ");
const key = (s) => clean(s).toLowerCase();

/**
 * Pick a position from the masterlist, or add a new one with "+ Add "…"".
 * Value-based for react-hook-form: `value` is a position id ("" = none), `onChange(id)`.
 */
function PositionCombobox({ id, value, onChange, onBlur, ref, invalid, disabled }) {
  const positions = usePositions();
  const create = useCreatePosition();
  const [q, setQ] = useState("");

  const all = positions.data ?? [];
  const selected = all.find((p) => p.id === value) ?? null;

  // While the input still shows the selected name, list everything.
  const typed = selected && q === selected.name ? "" : key(q);
  const matches = typed ? all.filter((p) => p.name.toLowerCase().includes(typed)) : all;
  const exact = typed && all.some((p) => p.name.toLowerCase() === typed);
  const items = typed && !exact ? [...matches, { id: "__create", name: clean(q), create: true }] : matches;

  const pick = async (item) => {
    if (!item) return onChange("");
    if (!item.create) return onChange(item.id);
    try {
      const created = await create.mutateAsync(item.name);
      onChange(created.id);
    } catch {
      // the toast shows the error; keep what the user typed
    }
  };

  const emptyText = positions.isPending
    ? "Loading positions…"
    : positions.isError
      ? "Couldn't load positions."
      : "Type a name to add a position.";

  return (
    <Combobox
      items={items}
      filter={null}
      value={selected}
      onValueChange={pick}
      onInputValueChange={setQ}
      onOpenChange={(open) => !open && onBlur?.()}
      itemToStringLabel={(i) => i.name}
      isItemEqualToValue={(a, b) => a.id === b.id}
      disabled={disabled || create.isPending}
    >
      <ComboboxInput
        id={id}
        ref={ref}
        placeholder={create.isPending ? "Adding position…" : "Search or add a position"}
        aria-invalid={invalid || undefined}
        className="h-11 w-full"
        showClear
        disabled={disabled || create.isPending}
      />
      <ComboboxContent>
        <ComboboxEmpty>{emptyText}</ComboboxEmpty>
        <ComboboxList>
          {(item) => (
            <ComboboxItem key={item.id} value={item}>
              {item.create ? (
                <span className="flex items-center gap-2 text-sm font-medium text-primary">
                  <Plus className="size-4" />
                  Add “{item.name}”
                </span>
              ) : (
                <span className="text-sm">{item.name}</span>
              )}
            </ComboboxItem>
          )}
        </ComboboxList>
      </ComboboxContent>
    </Combobox>
  );
}

export default PositionCombobox;

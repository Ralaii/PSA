import { Select } from "@base-ui/react/select";
import { CheckIcon, ChevronDownIcon } from "lucide-react";
import { cn } from "@/lib/utils";

// Base UI uses null for "nothing picked"; forms here use "".
const toInner = (v) => (v === "" || v === undefined ? null : v);
const toOuter = (v) => (v === null ? "" : v);

const triggerClass =
  "flex h-11 w-full cursor-pointer items-center justify-between gap-2 rounded-lg border-[1.5px] border-input dark:border bg-transparent pl-3 pr-3 text-left text-sm outline-none " +
  "focus-visible:border-ring focus-visible:ring-3 focus-visible:ring-ring/50 " +
  "aria-invalid:border-destructive aria-invalid:ring-destructive/20 " +
  "data-disabled:cursor-not-allowed data-disabled:opacity-50 dark:bg-input/30";

const popupClass =
  "max-h-(--available-height) min-w-(--anchor-width) origin-(--transform-origin) overflow-hidden rounded-lg bg-popover text-popover-foreground shadow-md ring-1 ring-foreground/10 duration-100 " +
  "data-open:animate-in data-open:fade-in-0 data-open:zoom-in-95 data-closed:animate-out data-closed:fade-out-0 data-closed:zoom-out-95";

const itemClass =
  "relative flex w-full cursor-default items-center gap-2 rounded-md py-1.5 pr-8 pl-2 text-sm outline-hidden select-none " +
  "data-highlighted:bg-accent data-highlighted:text-accent-foreground data-disabled:pointer-events-none data-disabled:opacity-50";

/**
 * Styled replacement for <select>, matching EntityCombobox's popup.
 * Value-based like a native select: `value` is a string ("" = none), `onChange(value)`.
 * With react-hook-form, render it through <Controller> and spread `field` onto it.
 *
 * options: [{ value, label }]. An option with value "" is a selectable "none" row.
 */
export function FormSelect({
  id,
  value,
  onChange,
  onBlur,
  options,
  placeholder = "Select...",
  disabled,
  invalid,
  className,
  ref,
  name,
  "aria-label": ariaLabel,
}) {
  const items = options.map((o) => ({ value: toInner(o.value), label: o.label }));

  return (
    <Select.Root
      items={items}
      value={toInner(value)}
      onValueChange={(v) => onChange?.(toOuter(v))}
      onOpenChange={(open) => !open && onBlur?.()}
      disabled={disabled}
      name={name}
    >
      <Select.Trigger
        id={id}
        ref={ref}
        aria-label={ariaLabel}
        aria-invalid={invalid || undefined}
        className={cn(triggerClass, className)}
      >
        <Select.Value
          placeholder={placeholder}
          className="truncate data-placeholder:text-muted-foreground"
        />
        <Select.Icon className="shrink-0 text-muted-foreground">
          <ChevronDownIcon className="size-4" />
        </Select.Icon>
      </Select.Trigger>

      <Select.Portal>
        <Select.Positioner sideOffset={6} alignItemWithTrigger={false} className="isolate z-50">
          <Select.Popup className={popupClass}>
            <Select.List className="no-scrollbar max-h-72 scroll-py-1 overflow-y-auto overscroll-contain p-1">
              {items.map((o) => (
                <Select.Item key={o.value ?? "__none"} value={o.value} className={itemClass}>
                  <Select.ItemText>{o.label}</Select.ItemText>
                  <Select.ItemIndicator className="pointer-events-none absolute right-2 flex size-4 items-center justify-center">
                    <CheckIcon className="size-4" />
                  </Select.ItemIndicator>
                </Select.Item>
              ))}
            </Select.List>
          </Select.Popup>
        </Select.Positioner>
      </Select.Portal>
    </Select.Root>
  );
}

import { STATUS_LABEL } from "../../projectStatus";

const ITEMS = Object.entries(STATUS_LABEL).map(([id, title]) => ({
  id,
  title,
  sub: "",
}));

const RESULT = { items: ITEMS, isPending: false };

export const projectStatusPicker = {
  label: "Status",
  placeholder: "Select status...",
  local: true,
  useSearch: () => RESULT,
};

export const findStatusItem = (id) => ITEMS.find((i) => i.id === id) ?? null;
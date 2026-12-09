import { useState } from "react";
import { DEBOUNCE } from "@/config/debounce";
import { useDebounced } from "@/hooks/useDebounced";

export const GLOBAL_SEARCH_PLACEHOLDER = "Search employees and projects…";

/**
 * The top bar's search is global on every page: it finds employees and projects and opens them.
 * Searching inside a page (a list's rows) is the page's own toolbar search.
 */
export function useTopbarSearch(delay = DEBOUNCE.search) {
  const [text, setText] = useState("");
  const debounced = useDebounced(text.trim(), delay);
  return { text, setText, debounced, placeholder: GLOBAL_SEARCH_PLACEHOLDER };
}

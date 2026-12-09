import { keepPreviousData, useQueries } from "@tanstack/react-query";
import { searchSources } from "../../config/searchSources";

// per source, so employees can't crowd out projects
const MAX_PER_SOURCE = 4;
const MIN_CHARS = 2;

export function useGlobalSearch(query = "") {
  const term = query.trim().toLowerCase();
  const enabled = term.length >= MIN_CHARS;

  const results = useQueries({
    queries: searchSources.map((s) => ({
      queryKey: ["global-search", s.key, term],
      queryFn: () => s.search(term),
      enabled,
      staleTime: 30_000,
      placeholderData: keepPreviousData,
    })),
  });

  const groups = !enabled
    ? []
    : searchSources
        .map((source, i) => {
          const data = results[i].data ?? [];
          return { source, items: data.slice(0, MAX_PER_SOURCE), total: data.length };
        })
        .filter((g) => g.items.length > 0);

  const isLoading = enabled && results.some((r) => r.isLoading);

  return { groups, isLoading, term: enabled ? term : "" };
}

import { Search, X } from "lucide-react";

/**
 * Search box for a page's toolbar: it filters what this page lists.
 * (The search in the top bar is global: it finds employees and projects from anywhere.)
 */
function ToolbarSearch({ value, onChange, placeholder = "Search…", label = "Search this page", className = "w-72" }) {
  return (
    <label className={`relative max-w-full shrink-0 ${className}`}>
      <span className="sr-only">{label}</span>
      <Search className="pointer-events-none absolute left-3 top-1/2 size-4 -translate-y-1/2 text-zinc-500" />
      <input
        type="search"
        value={value}
        onChange={(e) => onChange(e.target.value)}
        onKeyDown={(e) => e.key === "Escape" && value && onChange("")}
        placeholder={placeholder}
        className="h-9 w-full rounded-full border border-zinc-200 bg-white pl-9 pr-8 text-sm outline-none focus-visible:border-ring focus-visible:ring-3 focus-visible:ring-ring/50 dark:border-zinc-700 dark:bg-zinc-900 [&::-webkit-search-cancel-button]:hidden"
      />
      {value && (
        <button type="button" aria-label="Clear search" onClick={() => onChange("")}
          className="absolute right-2 top-1/2 -translate-y-1/2 cursor-pointer rounded-full p-1 text-zinc-500 hover:bg-zinc-200 dark:hover:bg-zinc-800">
          <X className="size-3.5" />
        </button>
      )}
    </label>
  );
}

export default ToolbarSearch;

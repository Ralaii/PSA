// A white card with a small titled header, used for the sections of detail pages.
// Pass `flush` to drop the body padding (for lists that draw their own rows).
function Panel({ title, action, children, className = "", flush = false }) {
  return (
    <section
      className={`min-w-0 rounded-xl border border-zinc-200 bg-white dark:border-zinc-800 dark:bg-zinc-900 ${className}`}
    >
      <div className="flex min-h-12 flex-wrap items-center justify-between gap-3 border-b border-zinc-200 px-5 py-2.5 dark:border-zinc-800">
        <h2 className="text-sm font-semibold text-zinc-900 dark:text-zinc-100">{title}</h2>
        {action}
      </div>
      <div className={flush ? "" : "p-5"}>{children}</div>
    </section>
  );
}

export default Panel;

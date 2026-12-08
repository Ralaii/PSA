// A centered "nothing here" message with an icon and an optional action.
// `bordered` draws a dashed box, for use on the page background rather than inside a card.
function EmptyState({ icon: Icon, title, body, action, bordered = false }) {
  return (
    <div
      className={`flex flex-col items-center px-6 py-12 text-center ${
        bordered ? "rounded-xl border border-dashed border-zinc-300 py-14 dark:border-zinc-700" : ""
      }`}
    >
      <div className="flex size-11 items-center justify-center rounded-full bg-zinc-200/70 text-zinc-500 dark:bg-zinc-800 dark:text-zinc-400">
        <Icon className="size-5" aria-hidden="true" />
      </div>
      {title && (
        <p className="mt-3 text-sm font-semibold text-zinc-900 dark:text-zinc-100">{title}</p>
      )}
      {body && <p className="mt-1 max-w-sm text-sm text-zinc-500 dark:text-zinc-400">{body}</p>}
      {action}
    </div>
  );
}

export function EmptyStateButton({ icon: Icon, label, onClick }) {
  return (
    <button
      type="button"
      onClick={onClick}
      className="mt-4 inline-flex cursor-pointer items-center gap-1.5 rounded-lg bg-blue-600 px-3.5 py-2 text-xs font-semibold text-white transition-colors hover:bg-blue-700"
    >
      <Icon className="size-4" aria-hidden="true" />
      {label}
    </button>
  );
}

export default EmptyState;

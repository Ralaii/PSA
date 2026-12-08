function NotBuiltTab({ icon: Icon, title, description }) {
  return (
    <div className="flex flex-col items-center justify-center rounded-xl border border-dashed border-zinc-300 bg-white px-6 py-16 text-center dark:border-zinc-700 dark:bg-zinc-900">
      {Icon && (
        <div className="mb-4 flex size-12 items-center justify-center rounded-full bg-zinc-100 text-xl text-zinc-500 dark:bg-zinc-800 dark:text-zinc-400">
          <Icon />
        </div>
      )}
      <h2 className="text-base font-semibold text-zinc-900 dark:text-zinc-100">{title}</h2>
      <p className="mt-1 max-w-sm text-sm text-zinc-500 dark:text-zinc-400">{description}</p>
      <span className="mt-4 rounded-full bg-zinc-100 px-3 py-1 text-xs font-medium text-zinc-600 dark:bg-zinc-800 dark:text-zinc-300">
        Not available yet
      </span>
    </div>
  );
}

export default NotBuiltTab;

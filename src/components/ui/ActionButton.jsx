const base =
  "inline-flex h-9 shrink-0 cursor-pointer items-center justify-center gap-1.5 whitespace-nowrap rounded-md px-2.5 text-xs font-semibold text-white shadow-sm transition-colors disabled:pointer-events-none disabled:opacity-50 @4xl:px-3.5";

const variants = {
  primary:
    "bg-blue-600 hover:bg-blue-700 active:bg-blue-800 dark:bg-transparent dark:outline-1 dark:hover:bg-zinc-400 dark:active:bg-zinc-800",
  danger:
    "bg-red-600 hover:bg-red-700 active:bg-red-800 dark:bg-transparent dark:outline-1 dark:outline-red-500 dark:hover:bg-red-950 dark:active:bg-red-900",
};

function ActionButton({
  icon: Icon,
  label,
  onClick,
  variant = "primary",
  className = "",
  ...props
}) {
  return (
    <button
      type="button"
      className={`${base} ${variants[variant]} ${className}`}
      onClick={onClick}
      aria-label={label}
      title={label}
      {...props}
    >
      <Icon className="size-4 shrink-0" aria-hidden="true" />
      <span className="hidden @4xl:inline">{label}</span>
    </button>
  );
}

export default ActionButton;
// Wraps every skeleton: announces loading once to screen readers.
export function Busy({ label, className, children, as: Tag = "div" }) {
  return (
    <Tag role="status" aria-busy="true" aria-live="polite" className={className}>
      <span className="sr-only">{label}</span>
      {children}
    </Tag>
  );
}

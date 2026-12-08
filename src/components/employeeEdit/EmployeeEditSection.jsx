import { sectionDomId } from "@/config/employee/employeeEditSections";

function EmployeeEditSection({ value, title, description, children }) {
  const id = sectionDomId(value);
  return (
    <section
      id={id}
      aria-labelledby={`${id}-title`}
      className="scroll-mt-28 rounded-xl border border-zinc-200 bg-white p-5 dark:border-zinc-800 dark:bg-zinc-900"
    >
      <h2 id={`${id}-title`} className="text-base font-semibold">
        {title}
      </h2>
      {description && <p className="mb-5 mt-1 text-sm text-muted-foreground">{description}</p>}
      {children}
    </section>
  );
}

export default EmployeeEditSection;
function EmployeeEditHeaderSection({ employee, fallbackName = "" }) {
  const initials = `${employee.firstName?.[0] ?? ""}${employee.lastName?.[0] ?? ""}`.toUpperCase();
  const meta = [employee.employeeNumber, employee.position, employee.branchName].filter(Boolean);

  return (
    <div className="flex items-center gap-4">
      <div className="flex size-16 shrink-0 items-center justify-center rounded-full bg-primary/10 text-xl font-semibold text-primary">
        {initials}
      </div>
      <div className="min-w-0">
        <h2 className="truncate text-xl font-semibold">
          {[employee.firstName, employee.lastName].filter(Boolean).join(" ") || fallbackName}
        </h2>
        <p className="truncate text-sm text-muted-foreground">{meta.join(" · ")}</p>
      </div>
    </div>
  );
}

export default EmployeeEditHeaderSection;
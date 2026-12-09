import { BsBriefcase, BsBuilding, BsCalendar3, BsClockHistory, BsGeoAlt } from "react-icons/bs";
import Card from "@/components/ui/Card";
import Badge from "@/components/ui/Badge";
import { getEmployeeStatus } from "@/config/employee/employeeStatus";
import { formatDate, getInitials } from "@/utils/format";
import { formatEnum } from "@/lib/format";
import { formatServiceLength } from "@/utils/employee";
import ReviewFlagBadge from "./ReviewFlagBadge";
import InfoStat from "../layout/InfoStat";

function EmployeeHeaderSection({ employee }) {
  const status = getEmployeeStatus(employee.status);
  const hired = employee.hireDate ? formatDate(employee.hireDate) : null;
  const service = employee.serviceLength;
  const serviceText = formatServiceLength(service);
  const subtitle = [employee.position, formatEnum(employee.category)].filter(Boolean).join(" · ");

  return (
    <Card>
      <div className="flex min-w-0 items-center gap-4 p-5">
        <div
          className="flex size-14 shrink-0 items-center justify-center rounded-full bg-blue-600/10 text-lg font-semibold text-blue-600 dark:bg-blue-400/10 dark:text-blue-400"
          aria-hidden="true"
        >
          {getInitials(employee.name)}
        </div>

        <div className="min-w-0">
          <p className="font-mono text-xs text-zinc-500 dark:text-zinc-400">
            {employee.employeeNumber}
          </p>
          <h1 className="truncate text-xl font-semibold text-zinc-900 dark:text-zinc-100">
            {employee.name}
          </h1>
          <div className="mt-1.5 flex flex-wrap items-center gap-2">
            <Badge cls={status.cls}>{status.label}</Badge>
            <ReviewFlagBadge serviceLength={service} />
            {subtitle && (
              <span className="truncate text-sm text-zinc-500 dark:text-zinc-400">{subtitle}</span>
            )}
          </div>
        </div>
      </div>

      <div className="grid grid-cols-1 divide-y divide-zinc-200 border-t border-zinc-200 sm:grid-cols-2 sm:divide-x sm:divide-y-0 lg:grid-cols-5 dark:divide-zinc-800 dark:border-zinc-800">
        <InfoStat icon={BsBriefcase} label="Position" value={employee.position} />
        <InfoStat icon={BsBuilding} label="Department" value={employee.department} />
        <InfoStat icon={BsGeoAlt} label="Branch" value={employee.branch?.name} />
        <InfoStat icon={BsCalendar3} label="Date hired" value={hired} />
        <InfoStat
          icon={BsClockHistory}
          label="Length of service"
          value={serviceText && `${serviceText} (${service.days.toLocaleString()} days)`}
        />
      </div>
    </Card>
  );
}

export default EmployeeHeaderSection;

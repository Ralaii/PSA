import { STATUS_DOT, STATUS_LABEL, STATUS_STYLES } from "@/config/projectStatus";

function StatusBadge({ status }) {
  return (
    <span
      className={`inline-flex items-center gap-1.5 whitespace-nowrap rounded-full border px-2 py-0.5 text-xs font-medium ${
        STATUS_STYLES[status] ?? STATUS_STYLES.PLANNING
      }`}
    >
      <span
        className={`size-1.5 rounded-full ${STATUS_DOT[status] ?? STATUS_DOT.PLANNING}`}
        aria-hidden="true"
      />
      {STATUS_LABEL[status] ?? status}
    </span>
  );
}

export function OverdueBadge() {
  return (
    <span className="inline-flex items-center whitespace-nowrap rounded-full border border-red-200 bg-red-50 px-2 py-0.5 text-xs font-medium text-red-700 dark:border-red-500/25 dark:bg-red-500/10 dark:text-red-300">
      Overdue
    </span>
  );
}

export default StatusBadge;

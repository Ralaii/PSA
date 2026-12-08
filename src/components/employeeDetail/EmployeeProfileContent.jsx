import { MapPin } from "lucide-react";
import { formatDate, formatEnum } from "@/lib/format";
import { formatAddress } from "@/utils/employee";
import Panel from "../ui/Panel";
import Field from "../ui/Field";
import EmptyState from "../ui/EmptyState";

const ADDRESS_ORDER = ["PRESENT", "PERMANENT", "RESIDENTIAL"];
const fieldGrid = "grid grid-cols-1 gap-x-8 gap-y-4 sm:grid-cols-2";

function AddressesPanel({ addresses }) {
  const sorted = [...addresses].sort(
    (a, b) => ADDRESS_ORDER.indexOf(a.addressType) - ADDRESS_ORDER.indexOf(b.addressType)
  );

  return (
    <Panel title="Addresses" flush>
      {sorted.length === 0 ? (
        <EmptyState icon={MapPin} body="No address on record." />
      ) : (
        <ul className="divide-y divide-zinc-100 dark:divide-zinc-800">
          {sorted.map((a) => (
            <li key={a.id} className="px-5 py-3.5">
              <p className="text-xs text-zinc-500 dark:text-zinc-400">
                {formatEnum(a.addressType)} address
              </p>
              <p className="mt-1 text-sm font-medium text-zinc-900 dark:text-zinc-100">
                {formatAddress(a) || "—"}
              </p>
            </li>
          ))}
        </ul>
      )}
    </Panel>
  );
}

function EmployeeProfileContent({ employee }) {
  return (
    <div className="space-y-4">
      <Panel title="Personal & Contact Information">
        <dl className={fieldGrid}>
          <Field label="Full name" value={employee?.name?.replace(/\s+/g, " ")} />
          <Field label="Birth date" value={formatDate(employee?.birthDate)} />
          <Field label="Gender" value={formatEnum(employee?.gender)} />
          <Field label="Civil status" value={formatEnum(employee?.civilStatus)} />
          <Field label="Email" value={employee?.email} href={`mailto:${employee?.email}`} copyable />
          <Field label="Mobile" value={employee?.phoneNum} mono copyable />
          <Field label="Telephone" value={employee?.telephoneNum} mono copyable />
        </dl>
      </Panel>

      <AddressesPanel addresses={employee?.addresses ?? []} />
    </div>
  );
}

export default EmployeeProfileContent;

import { useDashboard } from "@/hooks/useDashboard";
import { formatBytes } from "@/lib/format";
import StatCard from "@/components/dashboard/StatCard";
import LengthOfService from "@/components/dashboard/LengthOfService";
import ContractsEnding from "@/components/dashboard/ContractsEnding";

function Dashboard() {
  const { data, isPending, isError } = useDashboard();
  const stats = data?.stats;

  return (
    <div className="space-y-4">
      {isError && (
        <p role="alert" className="text-sm text-red-600 dark:text-red-400">
          Couldn't load the dashboard. Try reloading the page.
        </p>
      )}

      <section aria-label="Key figures" className="grid grid-cols-2 gap-4 lg:grid-cols-4">
        <StatCard label="Total personnel" value={stats?.personnel ?? "—"} isPending={isPending} />
        <StatCard label="Active contracts" value={stats?.activeContracts ?? "—"} isPending={isPending} />
        <StatCard label="COEs issued this month" value={stats?.coesThisMonth ?? "—"} isPending={isPending} />
        <StatCard
          label="Files stored"
          value={stats?.files ?? "—"}
          hint={stats ? formatBytes(stats.filesBytes) : null}
          isPending={isPending}
        />
      </section>

      <div className="grid gap-4 lg:grid-cols-2">
        <LengthOfService rows={data?.longestServing} asOf={data?.asOf} isPending={isPending} isError={isError} />
        <ContractsEnding data={data?.contractsEnding} asOf={data?.asOf} isPending={isPending} isError={isError} />
      </div>
    </div>
  );
}

export default Dashboard;

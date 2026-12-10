import Card from "@/components/ui/Card";
import { Skeleton } from "@/components/ui/skeleton";

function StatCard({ label, value, hint, isPending }) {
  return (
    <Card className="p-4">
      <p className="text-sm text-zinc-500 dark:text-zinc-400">{label}</p>
      {isPending ? (
        <Skeleton aria-hidden="true" className="mt-2 h-7 w-12" />
      ) : (
        <p className="mt-1 text-2xl font-semibold tabular-nums text-zinc-900 dark:text-zinc-50">{value}</p>
      )}
      {hint && !isPending && <p className="mt-0.5 text-xs text-zinc-500 dark:text-zinc-400">{hint}</p>}
      {/* keeps the card the same height while loading */}
      {hint && isPending && <Skeleton aria-hidden="true" className="mt-1.5 h-3 w-24" />}
    </Card>
  );
}

export default StatCard;

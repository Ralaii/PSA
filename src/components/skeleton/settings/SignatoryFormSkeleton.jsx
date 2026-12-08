// Settings › COE signatory.
import { Skeleton } from "@/components/ui/skeleton";
import { Busy } from "../shared/Busy";
import { FieldsSkeleton } from "../shared/FormSkeleton";

/** Settings › COE signatory: the fields beside the certificate preview. */
export function SignatoryFormSkeleton({ label = "Loading signatory…" }) {
  return (
    <Busy label={label} className="rounded-xl border border-zinc-200 bg-white p-5 dark:border-zinc-800 dark:bg-zinc-900">
      <div aria-hidden="true" className="grid gap-6 lg:grid-cols-[minmax(0,1fr)_minmax(0,22rem)]">
        <FieldsSkeleton fields={5} />
        <Skeleton className="h-48 w-full rounded-lg" />
      </div>
    </Busy>
  );
}

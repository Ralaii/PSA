import { ClipboardList } from "lucide-react";
import Panel from "../ui/Panel";
import EmptyState from "../ui/EmptyState";
import { Button } from "@/components/ui/button";
import CoeRequestTableSkeleton from "@/components/coe/CoeRequestTableSkeleton";
import CoeRequestTable from "@/components/coe/CoeRequestTable";
import { useCoeRequests } from "@/hooks/useHr";
import { errorMessage } from "@/utils/apiError";

/**
 * Every COE this person asked for (walk-in or email), newest first. Requests are logged from
 * Generate COE; previews aren't logged.
 */
function EmployeeCoeRequestsContent({ employeeNumber }) {
  const { data, isPending, isError, error, refetch } = useCoeRequests(employeeNumber);

  if (isPending) {
    return (
      <Panel title="COE Logged Requests" flush>
        <CoeRequestTableSkeleton rows={3} />
      </Panel>
    );
  }
  if (isError) {
    return (
      <div className="space-y-3">
        <p className="text-sm text-destructive">{errorMessage(error)}</p>
        <Button variant="outline" onClick={() => refetch()}>Try again</Button>
      </div>
    );
  }

  const rows = data ?? [];

  return (
    <Panel title="COE Logged Requests" flush>
      {rows.length === 0 ? (
        <EmptyState
          icon={ClipboardList}
          title="No COE requests logged"
          body="When this person asks for a COE, open Generate COE and click Log request."
        />
      ) : (
        <CoeRequestTable rows={rows} />
      )}
    </Panel>
  );
}

export default EmployeeCoeRequestsContent;

import { useState } from "react";
import { Navigate, Outlet, useLocation } from "react-router";
import { useQueryClient } from "@tanstack/react-query";
import { useMe } from "../../hooks/useMe";
import ServerErrorModal from "../ui/ServerErrorModal";
import Spinner from "../ui/Spinner";
import { homeFor } from "../../config/constant/role";

// Only an unreachable or failing server is worth retrying; any other error means "not signed in".
const isServerProblem = (err) => err?.isNetworkError || err?.status >= 500;

/** Lets signed-in users through; with `roles`, only those roles. */
function ProtectedRoute({ roles }) {
  const queryClient = useQueryClient();
  const location = useLocation();
  const [stopped, setStopped] = useState(false);

  const { data: me, isPending, isError, error, isFetching, failureCount, refetch } =
    useMe({ enabled: !stopped });

  const toLogin = <Navigate to="/login" state={{ from: location }} replace />;

  // null: /me answered 401, or another request did (session expired, see main.jsx)
  if (me === null) return toLogin;
  if (isError && !isServerProblem(error)) return toLogin;

  if (me) {
    if (roles && !roles.includes(me.role)) return <Navigate to={homeFor(me.role)} replace />;
    return <Outlet context={{ user: me }} />;
  }

  if (stopped) {
    return (
      <ServerErrorModal
        stopped
        onRetry={() => { setStopped(false); refetch(); }}
        retrying={isFetching}
      />
    );
  }

  // first attempt still running: no error modal yet
  if (isPending && failureCount === 0) {
    return (
      <div className="flex h-screen items-center justify-center">
        <Spinner />
      </div>
    );
  }

  return (
    <ServerErrorModal
      onRetry={() => refetch()}
      onStop={() => {
        setStopped(true);
        queryClient.cancelQueries({ queryKey: ["me"] });
      }}
      retrying={isFetching}
    />
  );
}

export default ProtectedRoute;

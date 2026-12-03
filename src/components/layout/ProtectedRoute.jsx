import { useState } from "react";
import { Navigate, Outlet, useLocation } from "react-router";
import { useQueryClient } from "@tanstack/react-query";
import { useMe } from "../../hooks/useMe";
import ServerErrorModal from "../ui/ServerErrorModal";
import ServerDownBanner from "../ui/ServerDownBanner";
import Spinner from "../ui/Spinner";
import { ROLE_HOME } from "../../config/constant/role";

function ProtectedRoute({ roles }) {
  const queryClient = useQueryClient();
  const location = useLocation();
  const [stopped, setStopped] = useState(false);
  const [bannerDismissed, setBannerDismissed] = useState(false);

  const {
    data: me, isLoading, isError, error, isFetching, failureCount, refetch,
  } = useMe({ enabled: !stopped });

  const handleStop = () => {
    setStopped(true);
    setBannerDismissed(false);
    queryClient.cancelQueries({ queryKey: ["me"] });
  };

  const handleRetry = () => {
    setStopped(false);
    setBannerDismissed(false);
    refetch();
  };

  if (me) {
    if (roles && !roles.includes(me.role)) return <Navigate to={ROLE_HOME[me.role] ?? "/login"} replace />;
    return <Outlet context={{ user: me }} />;
  }

  if (me === null) {
    return <Navigate to={"/login"} state={{from: location}} replace/>
  }

  if (error?.status === 401) {
    return <Navigate to="/login" state={{ from: location }} replace />;
  }

  if (stopped) {
    return (
      <ServerErrorModal
        stopped
        onRetry={handleRetry}
        retrying={isFetching}
      />
    );
  }

  if (isLoading && failureCount === 0) {
  return (
    <div className="flex h-screen items-center justify-center">
      <Spinner />
    </div>
  );
}

  return (
    <ServerErrorModal
      onRetry={handleRetry}
      onStop={handleStop}
      retrying={isFetching}
    />
  );
}

export default ProtectedRoute;
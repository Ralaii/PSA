import { useState } from "react";
import { Navigate, Outlet, useLocation } from "react-router";
import { useMe } from "../../hooks/useMe";
import { ROLE_HOME } from "../../config/constant/role";
import ServerDownBanner from "../ui/ServerDownBanner";

function GuestRoute() {
  const [bannerDismissed, setBannerDismissed] = useState(false);

  const state = useLocation().state;
  const from = state?.from ? state.from.pathname + state.from.search : null;

  const { data: me, isError, error, isFetching, refetch } = useMe({ retry: false });

  if (me) return <Navigate to={from ?? ROLE_HOME[me.role] ?? "/login"} replace />;

  const serverDown = isError && (error?.isNetworkError || error?.status >= 500);

  return (
    <>
      <Outlet />

      {serverDown && !bannerDismissed && (
        <ServerDownBanner
          onRetry={refetch}
          onDismiss={() => setBannerDismissed(true)}
          retrying={isFetching}
        />
      )}
    </>
  );
}

export default GuestRoute;
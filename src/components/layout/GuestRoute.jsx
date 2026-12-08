import { useState } from "react";
import { Navigate, Outlet, useLocation } from "react-router";
import { useMe } from "../../hooks/useMe";
import { homeFor } from "../../config/constant/role";
import ServerDownBanner from "../ui/ServerDownBanner";
import Spinner from "../ui/Spinner";

/** Login and register: signed-in users are sent on to where they were going, or their home. */
function GuestRoute() {
  const [bannerDismissed, setBannerDismissed] = useState(false);

  const state = useLocation().state;
  const from = state?.from ? state.from.pathname + state.from.search : null;

  const { data: me, isPending, isError, error, isFetching, refetch } = useMe({ retry: false });

  if (me) return <Navigate to={from ?? homeFor(me.role)} replace />;

  // a signed-in user would otherwise see the login form flash before the redirect
  if (isPending) {
    return (
      <div className="flex h-screen items-center justify-center">
        <Spinner />
      </div>
    );
  }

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

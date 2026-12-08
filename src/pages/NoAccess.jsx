import { ShieldOff } from "lucide-react";
import { useOutletContext } from "react-router";
import useAuth from "../hooks/useAuth";

/** Signed in with a role that has no portal yet (e.g. USER or APPLICANT). */
function NoAccess() {
  const { user } = useOutletContext();
  const { logout, isLoggingOut } = useAuth();

  return (
    <div className="flex h-screen items-center justify-center bg-zinc-100 p-4 dark:bg-zinc-950">
      <div className="w-full max-w-sm rounded-xl border border-zinc-200 bg-white p-6 text-center shadow-sm dark:border-zinc-800 dark:bg-zinc-900">
        <div className="mx-auto mb-3 flex size-12 items-center justify-center rounded-full bg-amber-100 text-amber-600 dark:bg-amber-500/10 dark:text-amber-400">
          <ShieldOff size={22} />
        </div>
        <h1 className="text-lg font-semibold">No access yet</h1>
        <p className="mt-1 text-sm text-zinc-500 dark:text-zinc-400">
          You&apos;re signed in as <span className="font-medium">{user.name}</span>, but
          this system is only open to HR and admin staff for now.
        </p>
        <button
          type="button"
          onClick={() => logout()}
          disabled={isLoggingOut}
          className="mt-5 w-full cursor-pointer rounded-lg bg-zinc-900 py-2 text-sm font-medium text-white transition hover:bg-zinc-700 disabled:cursor-not-allowed disabled:opacity-60 dark:bg-white dark:text-zinc-900 dark:hover:bg-zinc-200"
        >
          {isLoggingOut ? "Logging out..." : "Log out"}
        </button>
      </div>
    </div>
  );
}

export default NoAccess;

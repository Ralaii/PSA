import { Link, useLocation } from "react-router";
import { MailWarning } from "lucide-react";
import { useEmailStatus, useSendVerification } from "@/hooks/useEmailStatus";

const barClass =
  "flex flex-wrap items-center gap-x-3 gap-y-1 border-b border-amber-200 bg-amber-50 px-4 py-2 text-sm text-amber-900 dark:border-amber-900/60 dark:bg-amber-950/40 dark:text-amber-200";
const buttonClass =
  "cursor-pointer rounded-md border border-amber-300 bg-white px-2.5 py-1 text-xs font-medium hover:bg-amber-100 disabled:opacity-60 dark:border-amber-800 dark:bg-transparent dark:hover:bg-amber-900/40";

/** Asks a signed-in person to confirm their email; password reset links only go to confirmed addresses. */
function EmailVerifyBanner() {
  const { data } = useEmailStatus();
  const send = useSendVerification();
  const { pathname } = useLocation();

  // My Profile has its own email card
  if (!data || data.verified || pathname === "/profile") return null;

  if (!data.email) {
    return (
      <div role="status" className={barClass}>
        <MailWarning size={16} aria-hidden="true" className="shrink-0" />
        <span className="min-w-0 flex-1">Your account has no email, so you can't reset your password if you forget it.</span>
        <Link to="/profile" className={buttonClass}>Add email</Link>
      </div>
    );
  }

  const sentText = send.data?.mailConfigured === false
    ? "Email isn't set up on this server, so no link was sent."
    : `Link sent to ${data.email}. It expires in 24 hours.`;

  return (
    <div role="status" className={barClass}>
      <MailWarning size={16} aria-hidden="true" className="shrink-0" />
      <span className="min-w-0 flex-1">
        {send.isSuccess ? sentText : (
          <>
            Confirm your email <span className="font-medium">{data.email}</span> so you can reset your password
            if you forget it.
          </>
        )}
      </span>
      {send.isError && <span className="text-red-700 dark:text-red-300">{send.error.message}</span>}
      {!send.isSuccess && (
        <button
          type="button"
          onClick={() => send.mutate()}
          disabled={send.isPending}
          className={buttonClass}
        >
          {send.isPending ? "Sending…" : "Send confirmation link"}
        </button>
      )}
    </div>
  );
}

export default EmailVerifyBanner;

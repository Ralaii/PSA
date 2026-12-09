import { Link, useParams } from "react-router";
import { useQuery, useQueryClient } from "@tanstack/react-query";
import { useEffect } from "react";
import { verifyEmailRequest } from "@/services/authService";
import { emailStatusKey } from "@/hooks/useEmailStatus";
import { linkClass } from "@/components/auth/authUi";

/** /verify-email/:token: the page the confirmation link opens. Confirms straight away. */
function VerifyEmail() {
  const { token } = useParams();
  const queryClient = useQueryClient();

  // a query (not a mutation) so React's double render in development doesn't send it twice
  const result = useQuery({
    queryKey: ["verify-email", token],
    queryFn: () => verifyEmailRequest(token),
    retry: false,
    staleTime: Infinity,
    gcTime: Infinity,
    refetchOnWindowFocus: false,
  });

  useEffect(() => {
    if (result.isSuccess) queryClient.invalidateQueries({ queryKey: emailStatusKey });
  }, [result.isSuccess, queryClient]);

  if (result.isPending) {
    return <p className="text-center text-sm text-zinc-600 dark:text-zinc-400">Confirming your email…</p>;
  }

  if (result.isError) {
    return (
      <div className="space-y-4 text-center">
        <h1 className="text-2xl font-bold text-zinc-900 dark:text-zinc-100">Link not available</h1>
        <p className="text-sm text-zinc-600 dark:text-zinc-400">
          {result.error?.status === 404
            ? result.error.message
            : "We couldn't confirm your email. Please try again in a moment."}
        </p>
        <Link to="/verify-email" className={`text-sm ${linkClass}`}>Send a new link</Link>
      </div>
    );
  }

  return (
    <div className="space-y-4 text-center">
      <h1 className="text-2xl font-bold text-zinc-900 dark:text-zinc-100">Email confirmed</h1>
      <p className="text-sm text-zinc-600 dark:text-zinc-400">
        <span className="font-medium">{result.data.email}</span> is confirmed for the account{" "}
        <span className="font-medium">{result.data.username}</span>.
      </p>
      <Link to="/login" className={`text-sm ${linkClass}`}>Continue</Link>
    </div>
  );
}

export default VerifyEmail;

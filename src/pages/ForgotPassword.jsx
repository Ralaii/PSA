import { Link } from "react-router";
import { useMutation } from "@tanstack/react-query";
import { useForm } from "react-hook-form";
import { zodResolver } from "@hookform/resolvers/zod";
import { inputClass } from "../components/styles";
import { forgotPasswordSchema } from "@/config/auth/authSchema";
import { forgotPasswordRequest } from "@/services/authService";
import { FieldError, linkClass, submitClass } from "@/components/auth/authUi";

/** /forgot-password: asks for the account's email and sends a reset link. */
function ForgotPassword() {
  const send = useMutation({ mutationFn: ({ email }) => forgotPasswordRequest(email) });

  const {
    register,
    handleSubmit,
    getValues,
    formState: { errors },
  } = useForm({ resolver: zodResolver(forgotPasswordSchema), defaultValues: { email: "" } });

  if (send.isSuccess) {
    const mailOff = send.data?.mailConfigured === false;
    return (
      <div className="space-y-4 text-center">
        <h1 className="text-2xl font-bold text-zinc-900 dark:text-zinc-100">
          {mailOff ? "Email isn't set up" : "Check your email"}
        </h1>
        <p className="text-sm text-zinc-600 dark:text-zinc-400">
          {mailOff ? (
            "This server can't send email yet, so no reset link was sent. Ask an administrator to reset your access."
          ) : (
            <>
              If an active account has confirmed <span className="font-medium">{getValues("email")}</span>,
              we've sent it a link to choose a new password. The link expires in 30 minutes. Check your spam
              folder if it doesn't arrive. Never confirmed your email?{" "}
              <Link to="/verify-email" className={linkClass}>Send a confirmation link</Link>, or ask an
              administrator.
            </>
          )}
        </p>
        <Link to="/login" className={`text-sm ${linkClass}`}>Back to sign in</Link>
      </div>
    );
  }

  return (
    <>
      <header className="mb-6 text-center">
        <h1 className="text-2xl font-bold text-zinc-900 dark:text-zinc-100">Forgot your password?</h1>
        <p className="mt-1 text-sm text-zinc-600 dark:text-zinc-400">
          Enter your account's email and we'll send you a link to reset it.
        </p>
      </header>

      <form onSubmit={handleSubmit((v) => send.mutate(v))} className="space-y-4" noValidate>
        <div>
          <label htmlFor="email" className="sr-only">Email</label>
          <input {...register("email")} id="email" type="email" placeholder="Email"
            autoComplete="email" autoFocus className={inputClass} />
          <FieldError error={errors.email} />
        </div>

        {send.isError && (
          <p role="alert" className="text-sm text-red-600 dark:text-red-400">{send.error.message}</p>
        )}

        <button type="submit" disabled={send.isPending} className={submitClass}>
          {send.isPending ? "Sending..." : "Send reset link"}
        </button>
      </form>

      <p className="mt-4 text-center text-sm text-zinc-600 dark:text-zinc-400">
        Remembered it? <Link to="/login" className={linkClass}>Sign in</Link>
      </p>
    </>
  );
}

export default ForgotPassword;

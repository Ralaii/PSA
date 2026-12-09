import { useState } from "react";
import { Link, useNavigate, useParams } from "react-router";
import { useMutation, useQuery } from "@tanstack/react-query";
import { useForm } from "react-hook-form";
import { zodResolver } from "@hookform/resolvers/zod";
import { Eye, EyeOff } from "lucide-react";
import { toast } from "sonner";
import { inputClass } from "../components/styles";
import { resetPasswordSchema } from "@/config/auth/authSchema";
import { getPasswordResetRequest, resetPasswordRequest } from "@/services/authService";
import { FieldError, linkClass, submitClass } from "@/components/auth/authUi";

/** /reset-password/:token: the page the emailed reset link opens. */
function ResetPassword() {
  const { token } = useParams();
  const navigate = useNavigate();
  const [showPassword, setShowPassword] = useState(false);

  const link = useQuery({
    queryKey: ["password-reset", token],
    queryFn: () => getPasswordResetRequest(token),
    retry: false,
  });

  const reset = useMutation({
    mutationFn: ({ password }) => resetPasswordRequest(token, password),
    onSuccess: () => {
      toast.success("Password changed. Sign in with your new password.");
      navigate("/login", { replace: true });
    },
  });

  const {
    register,
    handleSubmit,
    formState: { errors },
  } = useForm({
    resolver: zodResolver(resetPasswordSchema),
    defaultValues: { password: "", confirmPassword: "" },
  });

  if (link.isPending) {
    return <p className="text-center text-sm text-zinc-600 dark:text-zinc-400">Checking your link…</p>;
  }

  if (link.isError) {
    return (
      <div className="space-y-4 text-center">
        <h1 className="text-2xl font-bold text-zinc-900 dark:text-zinc-100">Link not available</h1>
        <p className="text-sm text-zinc-600 dark:text-zinc-400">
          {link.error?.status === 404
            ? link.error.message
            : "We couldn't check this link. Please try again in a moment."}
        </p>
        <Link to="/forgot-password" className={`text-sm ${linkClass}`}>Send a new link</Link>
      </div>
    );
  }

  return (
    <>
      <header className="mb-6 text-center">
        <h1 className="text-2xl font-bold text-zinc-900 dark:text-zinc-100">Choose a new password</h1>
        <p className="mt-1 text-sm text-zinc-600 dark:text-zinc-400">
          For the account <span className="font-medium">{link.data.username}</span>. You'll be signed out on
          every device.
        </p>
      </header>

      <form onSubmit={handleSubmit((v) => reset.mutate(v))} className="space-y-4" noValidate>
        {/* lets password managers save the new password under the right account */}
        <input type="text" name="username" value={link.data.username} autoComplete="username" readOnly hidden />

        <div>
          <label htmlFor="password" className="sr-only">New password</label>
          <div className="relative">
            <input {...register("password")} id="password" type={showPassword ? "text" : "password"}
              placeholder="New password" autoComplete="new-password" autoFocus className={`${inputClass} pr-11`} />
            <button
              type="button"
              onClick={() => setShowPassword((v) => !v)}
              aria-label={showPassword ? "Hide password" : "Show password"}
              className="absolute inset-y-0 right-0 flex w-11 cursor-pointer items-center justify-center text-zinc-500 hover:text-zinc-900 dark:hover:text-zinc-100"
            >
              {showPassword ? <EyeOff size={18} /> : <Eye size={18} />}
            </button>
          </div>
          <FieldError error={errors.password} />
        </div>

        <div>
          <label htmlFor="confirmPassword" className="sr-only">Confirm new password</label>
          <input {...register("confirmPassword")} id="confirmPassword" type={showPassword ? "text" : "password"}
            placeholder="Confirm new password" autoComplete="new-password" className={inputClass} />
          <FieldError error={errors.confirmPassword} />
        </div>

        {reset.isError && (
          <p role="alert" className="text-sm text-red-600 dark:text-red-400">{reset.error.message}</p>
        )}

        <button type="submit" disabled={reset.isPending} className={submitClass}>
          {reset.isPending ? "Saving..." : "Change password"}
        </button>
      </form>
    </>
  );
}

export default ResetPassword;

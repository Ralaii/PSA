import { useState } from "react";
import { Link, useNavigate, useParams } from "react-router";
import { useMutation, useQuery } from "@tanstack/react-query";
import { useForm } from "react-hook-form";
import { zodResolver } from "@hookform/resolvers/zod";
import { Eye, EyeOff } from "lucide-react";
import { toast } from "sonner";
import { inputClass } from "../components/styles";
import { acceptInviteSchema } from "@/config/auth/authSchema";
import { acceptInvitationRequest, getInvitationRequest } from "@/services/authService";

const ROLE_LABEL = { HR: "HR", ADMIN: "Admin" };

function FieldError({ error }) {
  if (!error) return null;
  return (
    <p role="alert" className="mt-1 text-sm text-red-600 dark:text-red-400">
      {error.message}
    </p>
  );
}

/** /invite/:token: the page an invitation link opens. */
function AcceptInvite() {
  const { token } = useParams();
  const navigate = useNavigate();
  const [showPassword, setShowPassword] = useState(false);

  const invite = useQuery({
    queryKey: ["invitation", token],
    queryFn: () => getInvitationRequest(token),
    retry: false,
  });

  const accept = useMutation({
    mutationFn: (fields) => acceptInvitationRequest(token, fields),
    onSuccess: () => {
      toast.success("Your account is ready. Sign in with your new username and password.");
      navigate("/login", { replace: true });
    },
  });

  const {
    register,
    handleSubmit,
    formState: { errors },
  } = useForm({
    resolver: zodResolver(acceptInviteSchema),
    defaultValues: { firstName: "", lastName: "", username: "", password: "", confirmPassword: "" },
  });

  const onSubmit = ({ firstName, lastName, username, password }) =>
    accept.mutate({ firstName, lastName, username, password });

  if (invite.isPending) {
    return <p className="text-center text-sm text-zinc-600 dark:text-zinc-400">Checking your invitation…</p>;
  }

  if (invite.isError) {
    return (
      <div className="space-y-4 text-center">
        <h1 className="text-2xl font-bold text-zinc-900 dark:text-zinc-100">Invitation not available</h1>
        <p className="text-sm text-zinc-600 dark:text-zinc-400">
          {invite.error?.status === 404
            ? invite.error.message
            : "We couldn't check this invitation. Please try again in a moment."}
        </p>
        <Link to="/login" className="text-sm text-blue-600 hover:underline dark:text-blue-400">
          Go to sign in
        </Link>
      </div>
    );
  }

  const { email, role } = invite.data;

  return (
    <>
      <header className="mb-6 text-center">
        <h1 className="text-2xl font-bold text-zinc-900 dark:text-zinc-100">Set up your account</h1>
        <p className="mt-1 text-sm text-zinc-600 dark:text-zinc-400">
          You were invited as <span className="font-medium">{ROLE_LABEL[role] ?? role}</span> for{" "}
          <span className="font-medium">{email}</span>
        </p>
      </header>

      <form onSubmit={handleSubmit(onSubmit)} className="space-y-4" noValidate>
        <div className="grid grid-cols-2 gap-3">
          <div>
            <label htmlFor="firstName" className="sr-only">First name</label>
            <input {...register("firstName")} id="firstName" placeholder="First name"
              autoComplete="given-name" className={inputClass} />
            <FieldError error={errors.firstName} />
          </div>
          <div>
            <label htmlFor="lastName" className="sr-only">Last name</label>
            <input {...register("lastName")} id="lastName" placeholder="Last name"
              autoComplete="family-name" className={inputClass} />
            <FieldError error={errors.lastName} />
          </div>
        </div>

        <div>
          <label htmlFor="username" className="sr-only">Username</label>
          <input {...register("username")} id="username" placeholder="Username"
            autoComplete="username" className={inputClass} />
          <FieldError error={errors.username} />
        </div>

        <div>
          <label htmlFor="password" className="sr-only">Password</label>
          <div className="relative">
            <input {...register("password")} id="password" type={showPassword ? "text" : "password"}
              placeholder="Password" autoComplete="new-password" className={`${inputClass} pr-11`} />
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
          <label htmlFor="confirmPassword" className="sr-only">Confirm password</label>
          <input {...register("confirmPassword")} id="confirmPassword" type={showPassword ? "text" : "password"}
            placeholder="Confirm password" autoComplete="new-password" className={inputClass} />
          <FieldError error={errors.confirmPassword} />
        </div>

        {accept.isError && (
          <p role="alert" className="text-sm text-red-600 dark:text-red-400">{accept.error.message}</p>
        )}

        <button
          type="submit"
          disabled={accept.isPending}
          className="w-full cursor-pointer rounded-lg bg-zinc-900 px-3 py-2.5 font-medium text-white transition hover:bg-zinc-700 focus:outline-none focus:ring-2 focus:ring-zinc-900/40 focus:ring-offset-2 disabled:cursor-not-allowed disabled:opacity-60 dark:bg-zinc-100 dark:text-zinc-900 dark:hover:bg-zinc-300 dark:focus:ring-zinc-100/40 dark:focus:ring-offset-zinc-900"
        >
          {accept.isPending ? "Creating account..." : "Create account"}
        </button>
      </form>

      <p className="mt-4 text-center text-sm text-zinc-600 dark:text-zinc-400">
        Already have an account?{" "}
        <Link to="/login" className="text-blue-600 hover:underline dark:text-blue-400">Sign in</Link>
      </p>
    </>
  );
}

export default AcceptInvite;

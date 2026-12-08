import { useState } from "react";
import { Link } from "react-router";
import { Eye, EyeOff } from "lucide-react";
import { inputClass } from "../components/styles";
import useAuth from "../hooks/useAuth";
import { zodResolver } from "@hookform/resolvers/zod";
import SpinnerOverlay from "../components/ui/SpinnerOverlay";
import { useForm } from "react-hook-form"
import { registerSchema } from "@/config/auth/authSchema";

function Register() {
  const [showPassword, setShowPassword] = useState(false);
  const [confirmShowPassword, setConfirmShowPassword] = useState(false);

  const {
    isRegistering: loading,
    register: registerUser,
  } = useAuth();

  const {
    register,
    handleSubmit,
    formState: { errors },
  } = useForm({
    resolver: zodResolver(registerSchema),
    defaultValues: {
      firstName: "",
      lastName: "",
      email: "",
      username: "",
      password: "",
      confirmPassword: ""
    },
  })

  const onSubmit = (data) => registerUser(data);

  return (
    <>
      <header className="mb-6 text-center">
        <h1 className="text-2xl font-bold text-zinc-900 dark:text-zinc-100">
          Create account
        </h1>
        <p className="mt-1 text-sm text-zinc-600 dark:text-zinc-400">
          An admin approves new accounts before you can sign in
        </p>
      </header>

      <form onSubmit={handleSubmit(onSubmit)} className="space-y-4">

        <div className="grid grid-cols-2 gap-3">
          <div>
            <label htmlFor="firstName" className="sr-only">First name</label>
            <input
              {...register("firstName")}
              id="firstName"
              type="text"
              placeholder="First name"
              autoComplete="given-name"
              className={inputClass}
            />
            {errors.firstName && (
              <p role="alert" className="mt-1 text-sm text-red-600 dark:text-red-400">
                {errors.firstName.message}
              </p>
            )}
          </div>
          <div>
            <label htmlFor="lastName" className="sr-only">Last name</label>
            <input
              {...register("lastName")}
              id="lastName"
              type="text"
              placeholder="Last name"
              autoComplete="family-name"
              className={inputClass}
            />
            {errors.lastName && (
              <p role="alert" className="mt-1 text-sm text-red-600 dark:text-red-400">
                {errors.lastName.message}
              </p>
            )}
          </div>
        </div>

        <div>
          <label htmlFor="email" className="sr-only">Email (optional)</label>
          <input
            {...register("email")}
            id="email"
            type="email"
            placeholder="Email (optional)"
            autoComplete="email"
            className={inputClass}
          />
          {errors.email && (
            <p role="alert" className="mt-1 text-sm text-red-600 dark:text-red-400">
              {errors.email.message}
            </p>
          )}
        </div>

        <div>
          <label htmlFor="username" className="sr-only">Username</label>
          <input 
            {...register("username")}
              id="username" 
              type="text" 
              placeholder="Username"
              autoComplete="username" required className={inputClass} />
            {errors.username && (
              <p role="alert" className="mt-1 text-sm text-red-600 dark:text-red-400">
                {errors.username.message}
              </p>
            )}
        </div>

        <div>
          <label htmlFor="password" className="sr-only">Password</label>
          <div className="relative">
            <input
              id="password"
              name="password"
              type={showPassword ? "text" : "password"}
              placeholder="Password"
              autoComplete="new-password"
              {...register("password")}
              noValidate
              className={`${inputClass} pr-11`}
            />
            {errors.password && (
              <p role="alert" className="mt-1 text-sm text-red-600 dark:text-red-400">
                {errors.password.message}
              </p>
            )}
            <button
              type="button"
              onClick={() => setShowPassword((v) => !v)}
              aria-label={showPassword ? "Hide password" : "Show password"}
              className="absolute inset-y-0 right-0 flex w-11 cursor-pointer items-center justify-center text-zinc-500 hover:text-zinc-900 dark:hover:text-zinc-100"
            >
              {showPassword ? <EyeOff size={18} /> : <Eye size={18} />}
            </button>
          </div>
        </div>

        <div>
          <label htmlFor="confirmPassword" className="sr-only">Confirm password</label>
          <div className="relative">
            <input
              id="confirmPassword"
              name="confirmPassword"
              type={confirmShowPassword ? "text" : "password"}
              placeholder="Confirm password"
              autoComplete="new-password"
              {...register("confirmPassword")}
              className={`${inputClass} pr-11`}
            />
            {errors.confirmPassword && (
              <p role="alert" className="mt-1 text-sm text-red-600 dark:text-red-400">
                {errors.confirmPassword.message}
              </p>
            )}
            <button
              type="button"
              onClick={() => setConfirmShowPassword((v) => !v)}
              aria-label={confirmShowPassword ? "Hide password" : "Show password"}
              className="absolute inset-y-0 right-0 flex w-11 cursor-pointer items-center justify-center text-zinc-500 hover:text-zinc-900 dark:hover:text-zinc-100"
            >
              {confirmShowPassword ? <EyeOff size={18} /> : <Eye size={18} />}
            </button>
          </div>
        </div>

        <button
          type="submit"
          disabled={loading}
          className="w-full cursor-pointer rounded-lg bg-zinc-900 px-3 py-2.5 font-medium text-white transition hover:bg-zinc-700 focus:outline-none focus:ring-2 focus:ring-zinc-900/40 focus:ring-offset-2 disabled:cursor-not-allowed disabled:opacity-60 dark:bg-zinc-100 dark:text-zinc-900 dark:hover:bg-zinc-300 dark:focus:ring-zinc-100/40 dark:focus:ring-offset-zinc-900"
        >
          {loading ? "Creating account..." : "Register"}
        </button>
      </form>

      <p className="mt-4 text-center text-sm text-zinc-600 dark:text-zinc-400">
        Already have an account?{" "}
        <Link to="/login" className="text-blue-600 hover:underline dark:text-blue-400">
          Sign in
        </Link>
      </p>
    </>
  );
}

export default Register;
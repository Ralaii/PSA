import { useState } from "react";
import { Link } from "react-router";
import { Eye, EyeOff } from "lucide-react";
import { inputClass } from "../components/styles";
import useAuth from "../hooks/useAuth";
import { zodResolver } from "@hookform/resolvers/zod"; 
import { useForm } from "react-hook-form"
import { loginSchema } from "@/config/auth/authSchema";

function Login() {
  const [showPassword, setShowPassword] = useState(false);

  const { 
    login, 
    isLoggingIn: loading,
    error 
  } = useAuth();

  const {
    register,
    handleSubmit,
    formState: { errors },
  } = useForm({
    resolver: zodResolver(loginSchema),
    defaultValues: {
      username: "",
      password: ""
    },
  });

  const onSubmit = (data) => login({
    identifier: data.username,
    password: data.password
  });

  return (
    <>
      <header className="mb-6 text-center">
        <h1 className="text-2xl font-bold text-zinc-900 dark:text-zinc-100">
          Sign in
        </h1>
        <p className="mt-1 text-sm text-zinc-600 dark:text-zinc-400">
          Kindly provide your credentials to log in
        </p>
      </header>

      <form onSubmit={handleSubmit(onSubmit)} className="space-y-4" noValidate>
        <div>
          <label htmlFor="username" className="sr-only">Username or email</label>
          <input
            id="username"
            type="text"
            placeholder="Username or email"
            autoComplete="username"
            {...register("username")}
            className={inputClass}
          />
          {
            errors.username && (
              <p role="alert" className="mt-1 text-sm text-red-600 dark:text-red-400">
                {errors.username.message}
              </p>
            )
          }
        </div>

        <div>
          <label htmlFor="password" className="sr-only">Password</label>
          <div className="relative">
            <input
              id="password"
              type={showPassword ? "text" : "password"}
              placeholder="Password"
              autoComplete="current-password"
              {...register("password")}
              className={`${inputClass} pr-11`}
            />
            <button
              type="button"
              onClick={() => setShowPassword((v) => !v)}
              aria-label={showPassword ? "Hide password" : "Show password"}
              className="absolute inset-y-0 right-0 flex w-11 cursor-pointer items-center justify-center text-zinc-500 hover:text-zinc-900 dark:hover:text-zinc-100"
            >
              {showPassword ? <EyeOff size={18} /> : <Eye size={18} />}
            </button>
          </div>
          {
              errors.password && (
                <p role="alert" className="mt-1 text-sm text-red-600 dark:text-red-400">
                  {errors.password.message}
                </p>
              )
            }
          <p className="mt-2 block text-right text-sm">
            <Link to="/forgot-password" className=" text-blue-600 hover:underline dark:text-blue-400">
              Forgot password?
            </Link>
          </p>
        </div>

        {error && (
          <p role="alert" className="text-sm text-red-600 dark:text-red-400">
            {error}
          </p>
        )}

        <button
          type="submit"
          disabled={loading}
          className="w-full cursor-pointer rounded-lg bg-psa-navy px-3 py-2.5 font-medium text-white transition hover:bg-psa-blue focus:outline-none focus:ring-2 focus:ring-psa-blue/40 focus:ring-offset-2 disabled:cursor-not-allowed disabled:opacity-60 dark:bg-zinc-100 dark:text-zinc-900 dark:hover:bg-zinc-300 dark:focus:ring-zinc-100/40 dark:focus:ring-offset-zinc-900"
        >
          {loading ? "Signing in..." : "Log in"}
        </button>
      </form>

      {/* Self-registration is turned off: accounts come from invite links (Settings > Accounts).
          Bring this back with the /register route in App.jsx.
      <p className="mt-4 text-center text-sm text-zinc-600 dark:text-zinc-400">
        Don't have an account?{" "}
        <Link to="/register" className="text-blue-600 hover:underline dark:text-blue-400">
          Register
        </Link>
      </p>
      */}
    </>
  );
}

export default Login;
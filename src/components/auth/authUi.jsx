// Small pieces shared by the sign-in style pages (forgot / reset password).
export const submitClass =
  "w-full cursor-pointer rounded-lg bg-psa-navy px-3 py-2.5 font-medium text-white transition hover:bg-psa-blue focus:outline-none focus:ring-2 focus:ring-psa-blue/40 focus:ring-offset-2 disabled:cursor-not-allowed disabled:opacity-60 dark:bg-zinc-100 dark:text-zinc-900 dark:hover:bg-zinc-300 dark:focus:ring-zinc-100/40 dark:focus:ring-offset-zinc-900";

export const linkClass = "text-blue-600 hover:underline dark:text-blue-400";

export function FieldError({ error }) {
  if (!error) return null;
  return (
    <p role="alert" className="mt-1 text-sm text-red-600 dark:text-red-400">
      {error.message}
    </p>
  );
}

import { useState } from "react";
import { useForm } from "react-hook-form";
import { zodResolver } from "@hookform/resolvers/zod";
import { Mail } from "lucide-react";
import Card from "@/components/ui/Card";
import { inputClass } from "@/components/styles";
import { changeEmailSchema } from "@/config/auth/authSchema";
import { useChangeEmail, useEmailStatus, useSendVerification } from "@/hooks/useEmailStatus";
import { FieldError } from "@/components/auth/authUi";

const btn =
  "cursor-pointer rounded-md border border-zinc-300 px-3 py-1.5 text-sm font-medium hover:bg-zinc-100 disabled:cursor-not-allowed disabled:opacity-60 dark:border-zinc-700 dark:hover:bg-zinc-800";
const primaryBtn =
  "cursor-pointer rounded-md bg-zinc-900 px-3 py-1.5 text-sm font-medium text-white hover:bg-zinc-700 disabled:cursor-not-allowed disabled:opacity-60 dark:bg-zinc-100 dark:text-zinc-900 dark:hover:bg-zinc-300";

function StatusBadge({ verified }) {
  return verified ? (
    <span className="rounded bg-emerald-50 px-1.5 py-0.5 text-xs font-medium text-emerald-700 dark:bg-emerald-950/50 dark:text-emerald-300">
      Confirmed
    </span>
  ) : (
    <span className="rounded bg-amber-50 px-1.5 py-0.5 text-xs font-medium text-amber-700 dark:bg-amber-950/50 dark:text-amber-300">
      Not confirmed
    </span>
  );
}

/** My Profile › My email: any HR / Admin adds or changes their own email and confirms it. */
function MyEmailCard() {
  const { data, isPending } = useEmailStatus();
  const send = useSendVerification();
  const change = useChangeEmail();
  const [editing, setEditing] = useState(false);

  const {
    register,
    handleSubmit,
    reset,
    formState: { errors },
  } = useForm({ resolver: zodResolver(changeEmailSchema), defaultValues: { email: "", currentPassword: "" } });

  const openForm = () => {
    reset({ email: data?.email ?? "", currentPassword: "" });
    change.reset();
    setEditing(true);
  };

  const onSubmit = (values) =>
    change.mutate(values, {
      onSuccess: () => {
        setEditing(false);
        send.reset();
      },
    });

  if (isPending) return null;
  const email = data?.email;

  return (
    <Card className="mx-4 mt-4 px-5 py-4">
      <div className="flex flex-wrap items-center gap-3">
        <Mail size={18} aria-hidden="true" className="text-zinc-500" />
        <div className="min-w-0 flex-1">
          <p className="text-sm font-semibold text-zinc-900 dark:text-zinc-100">My email</p>
          {email ? (
            <p className="flex flex-wrap items-center gap-2 text-sm text-zinc-600 dark:text-zinc-400">
              <span className="truncate">{email}</span>
              <StatusBadge verified={data.verified} />
            </p>
          ) : (
            <p className="text-sm text-zinc-600 dark:text-zinc-400">
              No email yet. Add one so you can reset your password if you forget it.
            </p>
          )}
        </div>

        {!editing && (
          <div className="flex flex-wrap gap-2">
            {email && !data.verified && (
              <button type="button" className={btn} disabled={send.isPending || send.isSuccess} onClick={() => send.mutate()}>
                {send.isPending ? "Sending…" : send.isSuccess ? "Link sent" : "Send confirmation link"}
              </button>
            )}
            <button type="button" className={btn} onClick={openForm}>
              {email ? "Change email" : "Add email"}
            </button>
          </div>
        )}
      </div>

      {!editing && (change.isSuccess || send.isSuccess) && (
        <p className="mt-2 text-sm text-zinc-600 dark:text-zinc-400">
          {send.data?.mailConfigured === false
            ? "Email isn't set up on this server, so no link was sent."
            : `We sent a confirmation link to ${email}. Open it within 24 hours.`}
        </p>
      )}
      {send.isError && <p role="alert" className="mt-2 text-sm text-red-600 dark:text-red-400">{send.error.message}</p>}

      {editing && (
        <form onSubmit={handleSubmit(onSubmit)} className="mt-4 grid gap-3 sm:grid-cols-2" noValidate>
          <div>
            <label htmlFor="my-email" className="mb-1 block text-xs font-medium text-zinc-600 dark:text-zinc-400">
              {email ? "New email" : "Email"}
            </label>
            <input {...register("email")} id="my-email" type="email" autoComplete="email" autoFocus className={inputClass} />
            <FieldError error={errors.email} />
          </div>
          <div>
            <label htmlFor="my-password" className="mb-1 block text-xs font-medium text-zinc-600 dark:text-zinc-400">
              Current password
            </label>
            <input {...register("currentPassword")} id="my-password" type="password" autoComplete="current-password"
              className={inputClass} />
            <FieldError error={errors.currentPassword} />
          </div>

          <p className="text-xs text-zinc-500 sm:col-span-2">
            We'll send a confirmation link to this address. Until you open it, password reset emails won't be sent
            there. This also updates the email on your employee record.
          </p>
          {change.isError && (
            <p role="alert" className="text-sm text-red-600 dark:text-red-400 sm:col-span-2">{change.error.message}</p>
          )}

          <div className="flex gap-2 sm:col-span-2">
            <button type="submit" className={primaryBtn} disabled={change.isPending}>
              {change.isPending ? "Saving…" : "Save and send link"}
            </button>
            <button type="button" className={btn} onClick={() => setEditing(false)} disabled={change.isPending}>
              Cancel
            </button>
          </div>
        </form>
      )}
    </Card>
  );
}

export default MyEmailCard;

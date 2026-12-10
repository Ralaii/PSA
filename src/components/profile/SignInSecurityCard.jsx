import { useState } from "react";
import { useForm } from "react-hook-form";
import { zodResolver } from "@hookform/resolvers/zod";
import { useMutation, useQueryClient } from "@tanstack/react-query";
import { KeyRound, UserRound } from "lucide-react";
import { toast } from "sonner";
import Card from "@/components/ui/Card";
import { inputClass } from "@/components/styles";
import { changePasswordSchema, changeUsernameSchema } from "@/config/auth/authSchema";
import { changePasswordRequest, changeUsernameRequest } from "@/services/authService";
import { useMe } from "@/hooks/useMe";
import { FieldError } from "@/components/auth/authUi";

const btn =
  "cursor-pointer rounded-md border border-zinc-300 px-3 py-1.5 text-sm font-medium hover:bg-zinc-100 disabled:cursor-not-allowed disabled:opacity-60 dark:border-zinc-700 dark:hover:bg-zinc-800";
const primaryBtn =
  "cursor-pointer rounded-md bg-psa-navy px-3 py-1.5 text-sm font-medium text-white hover:bg-psa-blue disabled:cursor-not-allowed disabled:opacity-60 dark:bg-zinc-100 dark:text-zinc-900 dark:hover:bg-zinc-300";
const labelClass = "mb-1 block text-xs font-medium text-zinc-600 dark:text-zinc-400";

function Field({ id, label, error, ...input }) {
  return (
    <div>
      <label htmlFor={id} className={labelClass}>{label}</label>
      <input id={id} className={inputClass} {...input} />
      <FieldError error={error} />
    </div>
  );
}

function Row({ icon: Icon, title, value, open, onOpen, action, children }) {
  return (
    <div className="px-5 py-4">
      <div className="flex flex-wrap items-center gap-3">
        <Icon size={18} aria-hidden="true" className="text-zinc-500" />
        <div className="min-w-0 flex-1">
          <p className="text-sm font-semibold text-zinc-900 dark:text-zinc-100">{title}</p>
          <p className="truncate text-sm text-zinc-600 dark:text-zinc-400">{value}</p>
        </div>
        {!open && <button type="button" className={btn} onClick={onOpen}>{action}</button>}
      </div>
      {open && children}
    </div>
  );
}

function UsernameForm({ current, onDone }) {
  const queryClient = useQueryClient();
  const change = useMutation({
    mutationFn: changeUsernameRequest,
    onSuccess: (me) => {
      queryClient.setQueryData(["me"], me);
      queryClient.invalidateQueries({ queryKey: ["accounts"] });
      toast.success("Username changed. Use the new one next time you sign in.");
      onDone();
    },
  });
  const { register, handleSubmit, formState: { errors } } = useForm({
    resolver: zodResolver(changeUsernameSchema),
    defaultValues: { username: current ?? "", currentPassword: "" },
  });

  return (
    <form onSubmit={handleSubmit((v) => change.mutate(v))} className="mt-4 grid gap-3 sm:grid-cols-2" noValidate>
      <Field id="new-username" label="New username" autoComplete="username" autoFocus
        error={errors.username} {...register("username")} />
      <Field id="username-password" label="Current password" type="password" autoComplete="current-password"
        error={errors.currentPassword} {...register("currentPassword")} />
      {change.isError && (
        <p role="alert" className="text-sm text-red-600 dark:text-red-400 sm:col-span-2">{change.error.message}</p>
      )}
      <div className="flex gap-2 sm:col-span-2">
        <button type="submit" className={primaryBtn} disabled={change.isPending}>
          {change.isPending ? "Saving…" : "Save username"}
        </button>
        <button type="button" className={btn} onClick={onDone} disabled={change.isPending}>Cancel</button>
      </div>
    </form>
  );
}

function PasswordForm({ username, onDone }) {
  const change = useMutation({
    mutationFn: changePasswordRequest,
    onSuccess: () => {
      toast.success("Password changed. Your other devices were signed out.");
      onDone();
    },
  });
  const { register, handleSubmit, formState: { errors } } = useForm({
    resolver: zodResolver(changePasswordSchema),
    defaultValues: { currentPassword: "", newPassword: "", confirmPassword: "" },
  });

  return (
    <form onSubmit={handleSubmit((v) => change.mutate(v))} className="mt-4 grid gap-3 sm:grid-cols-3" noValidate>
      {/* lets password managers update the saved password for this account */}
      <input type="text" name="username" value={username ?? ""} autoComplete="username" readOnly hidden />
      <Field id="current-password" label="Current password" type="password" autoComplete="current-password" autoFocus
        error={errors.currentPassword} {...register("currentPassword")} />
      <Field id="new-password" label="New password" type="password" autoComplete="new-password"
        error={errors.newPassword} {...register("newPassword")} />
      <Field id="confirm-password" label="Confirm new password" type="password" autoComplete="new-password"
        error={errors.confirmPassword} {...register("confirmPassword")} />
      <p className="text-xs text-zinc-500 sm:col-span-3">
        At least 8 characters. You stay signed in here; every other device is signed out.
      </p>
      {change.isError && (
        <p role="alert" className="text-sm text-red-600 dark:text-red-400 sm:col-span-3">{change.error.message}</p>
      )}
      <div className="flex gap-2 sm:col-span-3">
        <button type="submit" className={primaryBtn} disabled={change.isPending}>
          {change.isPending ? "Saving…" : "Change password"}
        </button>
        <button type="button" className={btn} onClick={onDone} disabled={change.isPending}>Cancel</button>
      </div>
    </form>
  );
}

/** My Profile › Sign-in & security: change my own username and password. */
function SignInSecurityCard() {
  const { data: me } = useMe();
  const [open, setOpen] = useState(null); // "username" | "password" | null
  const username = me?.username;

  return (
    <Card className="mx-4 mt-4 divide-y divide-zinc-200 dark:divide-zinc-800">
      <Row icon={UserRound} title="Username" value={username ?? "—"} action="Change username"
        open={open === "username"} onOpen={() => setOpen("username")}>
        <UsernameForm current={username} onDone={() => setOpen(null)} />
      </Row>
      <Row icon={KeyRound} title="Password" value="You can also sign in with your verified email."
        action="Change password" open={open === "password"} onOpen={() => setOpen("password")}>
        <PasswordForm username={username} onDone={() => setOpen(null)} />
      </Row>
    </Card>
  );
}

export default SignInSecurityCard;

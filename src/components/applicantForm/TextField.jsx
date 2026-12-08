import { get, useFormContext } from "react-hook-form";
import { Input } from "@/components/ui/input";
import { Label } from "@/components/ui/label";

export const nativeSelectClass =
  "h-10 w-full rounded-md border border-input bg-background px-3 text-sm outline-none focus-visible:ring-2 focus-visible:ring-ring disabled:opacity-50";

export default function TextField({ name, label, required, rules, ...props }) {
  const { register, formState: { errors } } = useFormContext();
  const error = get(errors, name)?.message;

  return (
    <div className="flex flex-col gap-1.5">
      <Label htmlFor={name}>
        {label}
        {required && " *"}
      </Label>
      <Input
        id={name}
        className="h-10"
        aria-invalid={!!error}
        {...register(name, { ...(required && { required: `${label} is required` }), ...rules })}
        {...props}
      />
      {error && <p className="text-xs text-destructive">{error}</p>}
    </div>
  );
}
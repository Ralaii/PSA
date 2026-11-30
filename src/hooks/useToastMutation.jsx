import { useMutation, useQueryClient } from "@tanstack/react-query";
import { toast } from "sonner";

export function useToastMutation({
  mutationFn,
  invalidateKeys = [],
  messages = {},
  onSuccess,
  ...options
}) {
  const qc = useQueryClient();

  return useMutation({
    ...options,
    mutationFn: (variables) => {
      const promise = Promise.resolve()
        .then(() => mutationFn(variables));

      toast.promise(promise, {
        loading: messages.loading ?? "Saving...",
        success: messages.success ?? "Saved successfully.",
        error: (err) =>
          err?.isNetworkError
          ? err.message
          : err?.data?.message ?? messages.error ?? "Something went wrong..."
      });

      return promise;
    },
    onSuccess: (data, variables, context) => {
      invalidateKeys.forEach((queryKey) => qc.invalidateQueries({ queryKey }));
      return onSuccess?.(data, variables, context);
    },
  })
}
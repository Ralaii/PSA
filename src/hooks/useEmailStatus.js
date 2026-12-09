import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { changeEmailRequest, getEmailStatusRequest, sendVerificationRequest } from "@/services/authService";

export const emailStatusKey = ["email-status"];

/** The signed-in account's email and whether it's confirmed. */
export const useEmailStatus = () =>
  useQuery({
    queryKey: emailStatusKey,
    queryFn: getEmailStatusRequest,
    staleTime: 5 * 60 * 1000,
    refetchOnWindowFocus: true, // picks up a confirmation done in another tab
    retry: false,
  });

export const useSendVerification = () => useMutation({ mutationFn: sendVerificationRequest });

/** Add or change my own email; a confirmation link goes to the new address. */
export const useChangeEmail = () => {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: changeEmailRequest,
    onSuccess: (status) => {
      queryClient.setQueryData(emailStatusKey, status);
      queryClient.invalidateQueries({ queryKey: ["employees"] }); // the employee record shares the email
      queryClient.invalidateQueries({ queryKey: ["accounts"] });
    },
  });
};

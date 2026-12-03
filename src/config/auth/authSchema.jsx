import { z } from "zod";

export const loginSchema = z.object({
  username: z.string().trim().min(1, "Username is required"),
  password: z.string().trim().min(1, "Password is required")
})

export const registerSchema = z.object({
  username: z.string().trim().min(4, "Username must be at least 4 characters long").max(20, "Username must be at most 20 characters long"),
  password: z.string().trim().min(8, "Password must be at least 8 characters long"),
  confirmPassword: z.string().trim().min(8, "Confirm Password must be at least 8 characters long"),
}).refine((data) => data.password === data.confirmPassword, {
  message: "Passwords do not match",
  path: ["confirmPassword"],
});
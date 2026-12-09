import { z } from "zod";

export const loginSchema = z.object({
  username: z.string().trim().min(1, "Enter your username or email"),
  password: z.string().trim().min(1, "Password is required")
})

// the invite link page: email and role come from the invitation
export const acceptInviteSchema = z.object({
  firstName: z.string().trim().min(1, "First name is required").max(100, "First name is too long"),
  lastName: z.string().trim().min(1, "Last name is required").max(100, "Last name is too long"),
  username: z.string().trim().min(4, "Username must be at least 4 characters long").max(20, "Username must be at most 20 characters long"),
  password: z.string().min(8, "Password must be at least 8 characters long").max(72, "Password is too long"),
  confirmPassword: z.string().min(1, "Confirm your password"),
}).refine((data) => data.password === data.confirmPassword, {
  message: "Passwords do not match",
  path: ["confirmPassword"],
});

export const registerSchema = z.object({
  firstName: z.string().trim().min(1, "First name is required").max(100, "First name is too long"),
  lastName: z.string().trim().min(1, "Last name is required").max(100, "Last name is too long"),
  email: z.union([z.literal(""), z.string().trim().email("Enter a valid email address")]),
  username: z.string().trim().min(4, "Username must be at least 4 characters long").max(20, "Username must be at most 20 characters long"),
  password: z.string().trim().min(8, "Password must be at least 8 characters long"),
  confirmPassword: z.string().trim().min(8, "Confirm Password must be at least 8 characters long"),
}).refine((data) => data.password === data.confirmPassword, {
  message: "Passwords do not match",
  path: ["confirmPassword"],
});
export const forgotPasswordSchema = z.object({
  email: z.string().trim().min(1, "Enter your email").email("Enter a valid email address"),
});

export const changeEmailSchema = z.object({
  email: z.string().trim().min(1, "Enter your email").email("Enter a valid email address").max(255, "Email is too long"),
  currentPassword: z.string().min(1, "Enter your current password"),
});

export const changeUsernameSchema = z.object({
  username: z.string().trim()
    .min(4, "Username must be at least 4 characters long")
    .max(20, "Username must be at most 20 characters long")
    .regex(/^[A-Za-z0-9._-]+$/, "Use only letters, numbers, dots, dashes and underscores"),
  currentPassword: z.string().min(1, "Enter your current password"),
});

export const changePasswordSchema = z.object({
  currentPassword: z.string().min(1, "Enter your current password"),
  newPassword: z.string().min(8, "Password must be at least 8 characters long").max(72, "Password is too long"),
  confirmPassword: z.string().min(1, "Confirm your new password"),
}).refine((d) => d.newPassword === d.confirmPassword, {
  message: "Passwords do not match",
  path: ["confirmPassword"],
}).refine((d) => d.newPassword !== d.currentPassword, {
  message: "The new password must be different from the current one",
  path: ["newPassword"],
});

export const resetPasswordSchema = z.object({
  password: z.string().min(8, "Password must be at least 8 characters long").max(72, "Password is too long"),
  confirmPassword: z.string().min(1, "Confirm your password"),
}).refine((data) => data.password === data.confirmPassword, {
  message: "Passwords do not match",
  path: ["confirmPassword"],
});

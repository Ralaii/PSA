package com.example.psa.dto.request;

import com.example.psa.entity.People;
import com.example.psa.entity.User;
import com.example.psa.enums.AccountStatus;
import com.example.psa.enums.Role;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RegisterRequest(

        @NotBlank(message = "Username required")
        @Size(min = 4, max = 20, message = "Username must be between 4 and 20 characters")
        String username,

        @NotBlank(message = "Password must not be empty")
        @Size(min = 8, max = 72, message = "Password must be between 8 and 72 characters")
        String password,

        @NotBlank(message = "First name is required")
        @Size(max = 100, message = "First name is too long")
        String firstName,

        @NotBlank(message = "Last name is required")
        @Size(max = 100, message = "Last name is too long")
        String lastName,

        @Email(message = "Enter a valid email address")
        @Size(max = 255, message = "Email is too long")
        String email

) {
        /** Blank email becomes null, so it doesn't clash with other people's unique email. */
        public String cleanEmail() {
                return email == null || email.isBlank() ? null : email.trim();
        }

        public People toPeople() {
                People p = new People();
                p.setFirstName(firstName.trim());
                p.setLastName(lastName.trim());
                p.setEmail(cleanEmail());
                return p;
        }

        /** New sign-ups wait for an admin to give them a role in Settings > Accounts. */
        public User toEntity(String encryptedPassword, People people) {
                User user = new User();
                user.setPeople(people);
                user.setUsername(username.trim());
                user.setPassword(encryptedPassword);
                user.setRole(Role.APPLICANT);
                user.setStatus(AccountStatus.PENDING);
                return user;
        }
}

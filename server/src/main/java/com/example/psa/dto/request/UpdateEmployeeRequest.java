package com.example.psa.dto.request;

import com.example.psa.entity.Employee;
import com.example.psa.entity.People;
import com.example.psa.enums.CivilStatus;
import com.example.psa.enums.EmploymentCategory;
import com.example.psa.enums.EmploymentStatus;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.Pattern;

import java.time.LocalDate;
import java.util.UUID;
import java.util.function.Consumer;

public record UpdateEmployeeRequest(
        @Pattern(regexp = ".*\\S.*", message = "First name cannot be blank")
        String firstName,

        @Pattern(regexp = ".*\\S.*", message = "Last name cannot be blank")
        String lastName,

        String middleName,

//        @Pattern(regexp = ".*\\S.*", message = "Employee number cannot be blank")
        String employeeNum,

        UUID positionId,

        @Past(message = "Birth date must be in the past")
        LocalDate birthDate,

        CivilStatus civilStatus,
        String pagibigNum,
        String philhealthNum,
        String philsysNum,
        String tinNum,
        String telephoneNum,
        String phoneNum,

        @Email(message = "Invalid email format")
        @Pattern(regexp = ".*\\S.*", message = "Email cannot be blank")
        String email,

        EmploymentStatus status,
        EmploymentCategory category
) {
        /** Copies the plain fields. Uniqueness and position lookups stay in the service. */
        public void applyTo(Employee e) {
                People p = e.getPeople();
                setTrimmedIfPresent(firstName, p::setFirstName);
                setTrimmedIfPresent(lastName, p::setLastName);
                setIfPresent(birthDate, p::setBirthDate);
                setIfPresent(civilStatus, p::setCivilStatus);
                setIfPresent(status, e::setStatus);
                setIfPresent(category, e::setEmploymentCategory);

                setOptionalIfPresent(middleName, p::setMiddleName);
                setOptionalIfPresent(pagibigNum, p::setPagibigNum);
                setOptionalIfPresent(philhealthNum, p::setPhilhealthNum);
                setOptionalIfPresent(philsysNum, p::setPhilsysNum);
                setOptionalIfPresent(tinNum, p::setTinNum);
                setOptionalIfPresent(telephoneNum, p::setTelephoneNum);
                setOptionalIfPresent(phoneNum, p::setPhoneNum);
        }

        private static <T> void setIfPresent(T value, Consumer<T> setter) {
                if (value != null) setter.accept(value);
        }

        private static void setTrimmedIfPresent(String value, Consumer<String> setter) {
                if (value != null) setter.accept(value.trim());
        }

        private static void setOptionalIfPresent(String value, Consumer<String> setter) {
                if (value != null) {
                        String t = value.trim();
                        setter.accept(t.isBlank() ? null : t);
                }
        }
}
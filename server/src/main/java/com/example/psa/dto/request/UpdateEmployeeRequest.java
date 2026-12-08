package com.example.psa.dto.request;

import com.example.psa.entity.Employee;
import com.example.psa.entity.People;
import com.example.psa.enums.CivilStatus;
import com.example.psa.enums.Gender;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.util.UUID;
import java.util.function.Consumer;

public record UpdateEmployeeRequest(
        // ---- Personal (people) ----
        @Size(max = 100)
        @Pattern(regexp = ".*\\S.*", message = "First name cannot be blank")
        String firstName,

        @Size(max = 100)
        @Pattern(regexp = ".*\\S.*", message = "Last name cannot be blank")
        String lastName,

        @Size(max = 100)
        String middleName,

        @Past(message = "Birth date must be in the past")
        LocalDate birthDate,

        Gender gender,
        CivilStatus civilStatus,

        // ---- Contact (people) ----
        @Email(message = "Invalid email format")
        @Pattern(regexp = ".*\\S.*", message = "Email cannot be blank")
        String email,

        @Pattern(regexp = "^$|09\\d{9}", message = "Mobile must be 11 digits starting with 09")
        String phoneNum,

        @Size(max = 30)
        String telephoneNum,

        // ---- Government IDs (people); "" clears ----
        @Pattern(regexp = "^$|\\d{12}", message = "Pag-IBIG MID must be 12 digits")
        String pagibigNum,

        @Pattern(regexp = "^$|\\d{12}", message = "PhilHealth PIN must be 12 digits")
        String philhealthNum,

        @Pattern(regexp = "^$|\\d{16}", message = "PhilSys number must be 16 digits")
        String philsysNum,

        @Pattern(regexp = "^$|\\d{9}(\\d{3}(\\d{2})?)?", message = "TIN must be 9, 12 or 14 digits")
        String tinNum,

        // ---- Employment (employees), non-history fields ----
        @Size(max = 255)
        @Pattern(regexp = ".*\\S.*", message = "Department cannot be blank")
        String department,

        UUID branchId,

        LocalDate hireDate
) {
        /** Copies the plain fields. Email uniqueness and the branch lookup stay in the service. */
        public void applyTo(Employee e) {
                People p = e.getPeople();
                setTrimmedIfPresent(firstName, p::setFirstName);
                setTrimmedIfPresent(lastName, p::setLastName);
                setIfPresent(birthDate, p::setBirthDate);
                setIfPresent(gender, p::setGender);
                setIfPresent(civilStatus, p::setCivilStatus);

                setOptionalIfPresent(middleName, p::setMiddleName);
                setOptionalIfPresent(pagibigNum, p::setPagibigNum);
                setOptionalIfPresent(philhealthNum, p::setPhilhealthNum);
                setOptionalIfPresent(philsysNum, p::setPhilsysNum);
                setOptionalIfPresent(tinNum, p::setTinNum);
                setOptionalIfPresent(telephoneNum, p::setTelephoneNum);
                setOptionalIfPresent(phoneNum, p::setPhoneNum);

                setTrimmedIfPresent(department, e::setDepartment);
                setIfPresent(hireDate, e::setHireDate);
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
package com.example.psa.dto.request;

import com.example.psa.entity.Employee;
import com.example.psa.entity.People;
import com.example.psa.enums.CivilStatus;
import com.example.psa.enums.EmploymentCategory;
import com.example.psa.enums.Gender;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.util.Locale;
import java.util.UUID;

/**
 * Creates a person, their employee record and their first employment contract.
 * Not here on purpose:
 *  - status: new hires always start as EMPLOYED.
 *  - category: every new hire is CONTRACTUAL (see applyTo).
 */
public record CreateEmployeeRequest(
        // ---- Personal (people) ----
        @NotBlank(message = "First name is required")
        @Size(max = 100)
        String firstName,

        @NotBlank(message = "Last name is required")
        @Size(max = 100)
        String lastName,

        @Size(max = 100)
        String middleName,

        @Past(message = "Birth date must be in the past")
        LocalDate birthDate,

        Gender gender,
        CivilStatus civilStatus,

        // ---- Contact (people) ----
        @Email(message = "Invalid email format")
        @Size(max = 255)
        String email,

        @Pattern(regexp = "^$|09\\d{9}", message = "Mobile must be 11 digits starting with 09")
        String phoneNum,

        @Size(max = 30)
        String telephoneNum,

        // ---- Government IDs (people) ----
        @Pattern(regexp = "^$|\\d{12}", message = "Pag-IBIG MID must be 12 digits")
        String pagibigNum,

        @Pattern(regexp = "^$|\\d{12}", message = "PhilHealth PIN must be 12 digits")
        String philhealthNum,

        @Pattern(regexp = "^$|\\d{16}", message = "PhilSys number must be 16 digits")
        String philsysNum,

        @Pattern(regexp = "^$|\\d{9}(\\d{3}(\\d{2})?)?", message = "TIN must be 9, 12 or 14 digits")
        String tinNum,

        // ---- Employment (employees) ----
        @NotBlank(message = "Employee number is required")
        @Size(max = 50)
        String employeeNumber,

        @Size(max = 255)
        String department,

        UUID branchId,

        @NotNull(message = "Hire date is required")
        LocalDate hireDate,

        // ---- First contract (employment_contracts) ----
        @NotNull(message = "Position is required")
        UUID positionId,

        /* Defaults to hireDate when left empty. */
        LocalDate contractStartDate,

        /* Empty = open-ended. */
        LocalDate contractEndDate
) {
    @AssertTrue(message = "Contract end date must be on or after the start date")
    public boolean isContractRangeValid() {
        if (contractEndDate == null) return true;
        return !contractEndDate.isBefore(effectiveContractStart());
    }

    @AssertTrue(message = "Contract start date can't be before the hire date")
    public boolean isContractStartValid() {
        if (contractStartDate == null || hireDate == null) return true;
        return !contractStartDate.isBefore(hireDate);
    }

    /** The contract starts on contractStartDate, or on the hire date if none was given. */
    public LocalDate effectiveContractStart() {
        return contractStartDate != null ? contractStartDate : hireDate;
    }

    /** Lowercased and trimmed, or null when empty. Use this for the uniqueness check too. */
    public String normalizedEmail() {
        String e = blankToNull(email);
        return e == null ? null : e.toLowerCase(Locale.ROOT);
    }

    /** Builds the new people row. Uniqueness checks stay in the service. */
    public People toPeople() {
        return copyInto(new People());
    }

    /** Writes the person fields onto p (a new person, or the one behind an existing account). */
    public People copyInto(People p) {
        p.setFirstName(firstName.trim());
        p.setLastName(lastName.trim());
        p.setMiddleName(blankToNull(middleName));
        p.setBirthDate(birthDate);
        p.setGender(gender);
        p.setCivilStatus(civilStatus);

        p.setEmail(normalizedEmail());
        p.setPhoneNum(blankToNull(phoneNum));
        p.setTelephoneNum(blankToNull(telephoneNum));

        p.setPagibigNum(blankToNull(pagibigNum));
        p.setPhilhealthNum(blankToNull(philhealthNum));
        p.setPhilsysNum(blankToNull(philsysNum));
        p.setTinNum(blankToNull(tinNum));
        return p;
    }

    /** Trimmed employee number. Use this for the uniqueness check too. */
    public String normalizedEmployeeNumber() {
        return employeeNumber.trim();
    }

    /** Copies the plain employment fields and fixes the category to CONTRACTUAL.
     *  Position, branch and status are set by the service. */
    public void applyTo(Employee e) {
        e.setEmployeeNumber(normalizedEmployeeNumber());
        e.setDepartment(blankToNull(department));
        e.setHireDate(hireDate);
        e.setEmploymentCategory(EmploymentCategory.CONTRACTUAL);
    }

    private static String blankToNull(String value) {
        if (value == null) return null;
        String t = value.trim();
        return t.isEmpty() ? null : t;
    }
}
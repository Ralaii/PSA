package com.example.psa.dto.response.employee;

import com.example.psa.entity.Branch;
import com.example.psa.entity.Employee;
import com.example.psa.entity.People;
import com.example.psa.enums.CivilStatus;
import com.example.psa.enums.EmploymentStatus;
import com.example.psa.enums.Gender;

import java.time.LocalDate;
import java.util.UUID;

public record EmployeeEditResponse(
        UUID id,
        String employeeNumber,
        String position,
        EmploymentStatus status,

        // ---- Personal ----
        String firstName,
        String lastName,
        String middleName,
        LocalDate birthDate,
        Gender gender,
        CivilStatus civilStatus,

        // ---- Contact ----
        String email,
        String phoneNum,
        String telephoneNum,

        // ---- Government IDs ----
        String pagibigNum,
        String philhealthNum,
        String philsysNum,
        String tinNum,

        // ---- Employment ----
        String department,
        UUID branchId,
        String branchName,
        LocalDate hireDate
) {
    public static EmployeeEditResponse from(Employee e) {
        People p = e.getPeople();
        Branch b = e.getBranch();
        return new EmployeeEditResponse(
                e.getId(),
                e.getEmployeeNumber(),
                e.getPosition() == null ? null : e.getPosition().getName(),
                e.getStatus(),

                p.getFirstName(),
                p.getLastName(),
                p.getMiddleName(),
                p.getBirthDate(),
                p.getGender(),
                p.getCivilStatus(),

                p.getEmail(),
                p.getPhoneNum(),
                p.getTelephoneNum(),

                p.getPagibigNum(),
                p.getPhilhealthNum(),
                p.getPhilsysNum(),
                p.getTinNum(),

                e.getDepartment(),
                b == null ? null : b.getId(),
                b == null ? null : b.getName(),
                e.getHireDate()
        );
    }
}
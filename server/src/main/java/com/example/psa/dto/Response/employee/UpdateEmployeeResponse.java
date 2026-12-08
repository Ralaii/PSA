package com.example.psa.dto.response.employee;

import com.example.psa.entity.Employee;
import com.example.psa.entity.Position;
import com.example.psa.entity.People;
import com.example.psa.enums.CivilStatus;
import com.example.psa.enums.EmploymentStatus;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

public record UpdateEmployeeResponse(
        UUID id,
        String employeeNum,
        Position position,
        String firstName,
        String lastName,
        String middleName,
        LocalDate birthDate,
        CivilStatus civilStatus,
        String pagibigNum,
        String philhealthNum,
        String philsisNum,
        String tinNum,
        String telephoneNum,
        String phoneNum,
        String email,
        EmploymentStatus status,
        Instant updatedAt,
        String updatedBy
) {
    public static UpdateEmployeeResponse from(Employee e) {
        People p = e.getPeople();
        return new UpdateEmployeeResponse(
                e.getId(),
                e.getEmployeeNumber(),
                e.getPosition(),
                p.getFirstName(),
                p.getLastName(),
                p.getMiddleName(),
                p.getBirthDate(),
                p.getCivilStatus(),
                p.getPagibigNum(),
                p.getPhilhealthNum(),
                p.getPhilsysNum(),
                p.getTinNum(),
                p.getTelephoneNum(),
                p.getPhoneNum(),
                p.getEmail(),
                e.getStatus(),
                e.getUpdatedAt(),
                e.getUpdatedBy()
        );
    }

}

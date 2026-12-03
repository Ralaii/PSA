package com.example.psa.dto.response.employee;


import com.example.psa.entity.Employee;
import com.example.psa.entity.People;

import java.util.UUID;

public record EmployeeListResponse(
        UUID id,
        String employeeNumber,
        String name,
        String email,
        String position,
        String department,
        String phoneNum
) {
    // used by the JPQL projection
    public EmployeeListResponse(UUID id, String employeeNumber,
                                String firstName, String lastName, String middleName,
                                String email, String position,
                                String department, String phoneNum) {
        this(id, employeeNumber, buildName(firstName, lastName, middleName),
                email, position, department, phoneNum);
    }

    private static String buildName(String first, String last, String middle) {
        return first + " " + last + (middle != null && !middle.isBlank() ? " " + middle : "");
    }

    public static EmployeeListResponse from(Employee e) {
        People p = e.getPeople();
        return new EmployeeListResponse(
                e.getId(), e.getEmployeeNumber(),
                buildName(p.getFirstName(), p.getLastName(), p.getMiddleName()),
                p.getEmail(),
                e.getPosition() != null ? e.getPosition().getName() : null,
                e.getDepartment(),
                p.getPhoneNum());
    }
}
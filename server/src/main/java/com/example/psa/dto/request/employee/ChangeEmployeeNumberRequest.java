package com.example.psa.dto.request.employee;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ChangeEmployeeNumberRequest(
        @NotBlank(message = "Enter the new employee number.")
        @Size(max = 50, message = "Employee number is too long.")
        String employeeNumber
) {
}

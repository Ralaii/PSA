package com.example.psa.service;

import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class EmployeeNumberServiceTest {

    @Test
    void formatIsSrYearAndFourDigits() {
        assertEquals("SR-2025-0001", EmployeeNumberService.format(2025, 1));
        assertEquals("SR-2025-0042", EmployeeNumberService.format(2025, 42));
        assertEquals("SR-2025-12345", EmployeeNumberService.format(2025, 12345));
    }

    @Test
    void nextIsOneMoreThanTheHighestOfThatYear_ignoringOtherFormats() {
        List<String> numbers = Arrays.asList("SR-2025-0007", "SR-2025-0003", "SR-2024-0099", "EMP-0100",
                "SR-2025-00X1", null, "SR-2025-0010-OLD");
        assertEquals(8, EmployeeNumberService.nextSequence(numbers, 2025));
        assertEquals(100, EmployeeNumberService.nextSequence(numbers, 2024));
        assertEquals(1, EmployeeNumberService.nextSequence(numbers, 2026));
    }
}

package com.example.psa.dto.response.email;

/** The signed-in account's email and whether it's confirmed (email null = none on file). */
public record EmailStatusResponse(String email, boolean verified) {}

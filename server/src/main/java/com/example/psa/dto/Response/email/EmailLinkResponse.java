package com.example.psa.dto.response.email;

/** After asking for an emailed link. Says nothing about whether an account matched. */
public record EmailLinkResponse(boolean mailConfigured) {}

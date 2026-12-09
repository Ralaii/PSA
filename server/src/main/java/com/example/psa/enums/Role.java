package com.example.psa.enums;

public enum Role {
    APPLICANT,
    USER,
    ADMIN,
    HR,
    /** Exactly one (SUPERADMIN_USERNAME): everything an Admin can do, plus managing Admins. */
    SUPERADMIN
}
package com.example.psa.security;

import java.util.function.Supplier;

/**
 * Marks work the app does on its own behalf (nightly jobs, sign-in, sign-up, invite links), so the
 * database's Row Level Security lets it through. Must wrap the call from OUTSIDE the transaction:
 * the database is told who is asking when the connection is taken, which is when the transaction starts.
 */
public final class RlsContext {
    private static final ThreadLocal<Boolean> SYSTEM = new ThreadLocal<>();

    private RlsContext() {}

    public static boolean isSystem() {
        return Boolean.TRUE.equals(SYSTEM.get());
    }

    public static <T> T asSystem(Supplier<T> work) {
        Boolean before = SYSTEM.get();
        SYSTEM.set(Boolean.TRUE);
        try {
            return work.get();
        } finally {
            if (before == null) SYSTEM.remove(); else SYSTEM.set(before);
        }
    }

    public static void asSystem(Runnable work) {
        asSystem(() -> {
            work.run();
            return null;
        });
    }
}

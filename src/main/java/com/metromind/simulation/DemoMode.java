package com.metromind.simulation;

/**
 * Reset Demo is allowed only when METROMIND_DEMO_MODE=true.
 * It must never run against historical production records.
 */
public final class DemoMode {

    private DemoMode() {
    }

    public static boolean enabled() {
        return "true".equalsIgnoreCase(
                System.getenv("METROMIND_DEMO_MODE"));
    }
}

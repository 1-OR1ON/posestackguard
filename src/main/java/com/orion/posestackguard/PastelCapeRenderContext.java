package com.orion.posestackguard;

public final class PastelCapeRenderContext {
    private static final ThreadLocal<Boolean> ACTIVE = ThreadLocal.withInitial(() -> false);

    private PastelCapeRenderContext() {
    }

    public static boolean isActive() {
        return ACTIVE.get();
    }

    public static boolean enter() {
        boolean previous = ACTIVE.get();
        ACTIVE.set(true);
        return previous;
    }

    public static void exit(boolean previous) {
        if (previous) {
            ACTIVE.set(true);
        } else {
            ACTIVE.remove();
        }
    }
}

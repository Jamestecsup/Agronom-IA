package com.agronomia.backend.ai;

public final class MobileAiContext {
    private static final ThreadLocal<Boolean> MOBILE = new ThreadLocal<>();

    private MobileAiContext() {}

    public static void markMobile() {
        MOBILE.set(Boolean.TRUE);
    }

    public static boolean isMobile() {
        return Boolean.TRUE.equals(MOBILE.get());
    }

    public static void clear() {
        MOBILE.remove();
    }
}

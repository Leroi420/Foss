package de.baumann.browser.browser;

/** Time-based decisions only. Callers are responsible for maintaining last-use times. */
public final class TabLifecyclePolicy {
    public static final long SUSPEND_AFTER_MS = 15L * 60L * 1000L;
    public static final long CLOSE_AFTER_MS = 48L * 60L * 60L * 1000L;

    private TabLifecyclePolicy() {}

    /** A backwards wall-clock change must not make a tab immediately expire. */
    public static boolean isExpired(long lastUsed, long now) {
        return lastUsed > 0 && now >= lastUsed && now - lastUsed >= CLOSE_AFTER_MS;
    }

    /** Delay until expiry, or until the first suspension attempt for a live background tab. */
    public static long nextCheckDelay(long lastUsed, long now, boolean visible, boolean live) {
        long age = lastUsed > 0 && now >= lastUsed ? now - lastUsed : 0;
        long untilExpiry = age >= CLOSE_AFTER_MS ? 1 : CLOSE_AFTER_MS - age;
        if (!visible && live && age < SUSPEND_AFTER_MS) {
            return Math.min(untilExpiry, SUSPEND_AFTER_MS - age);
        }
        return untilExpiry;
    }

    /** The currently visible tab must never be suspended. */
    public static boolean shouldSuspend(long lastUsed, long now, boolean visible) {
        return !visible && lastUsed > 0 && now >= lastUsed
                && now - lastUsed >= SUSPEND_AFTER_MS;
    }
}

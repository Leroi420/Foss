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

    /** The currently visible tab must never be suspended. */
    public static boolean shouldSuspend(long lastUsed, long now, boolean visible) {
        return !visible && lastUsed > 0 && now >= lastUsed
                && now - lastUsed >= SUSPEND_AFTER_MS;
    }
}

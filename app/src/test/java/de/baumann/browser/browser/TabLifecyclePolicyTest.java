package de.baumann.browser.browser;

import org.junit.Test;
import static org.junit.Assert.*;

public class TabLifecyclePolicyTest {
    private static final long START = 1_700_000_000_000L;

    @Test public void suspensionBoundaryAndVisibleTab() {
        assertFalse(TabLifecyclePolicy.shouldSuspend(START, START + TabLifecyclePolicy.SUSPEND_AFTER_MS - 1, false));
        assertTrue(TabLifecyclePolicy.shouldSuspend(START, START + TabLifecyclePolicy.SUSPEND_AFTER_MS, false));
        assertFalse(TabLifecyclePolicy.shouldSuspend(START, START + TabLifecyclePolicy.SUSPEND_AFTER_MS, true));
    }

    @Test public void expiryBoundary() {
        assertFalse(TabLifecyclePolicy.isExpired(START, START + TabLifecyclePolicy.CLOSE_AFTER_MS - 1));
        assertTrue(TabLifecyclePolicy.isExpired(START, START + TabLifecyclePolicy.CLOSE_AFTER_MS));
    }

    @Test public void deadlinesAvoidPollingAndStillExpireUnsuspendedTabs() {
        assertEquals(TabLifecyclePolicy.SUSPEND_AFTER_MS, TabLifecyclePolicy.nextCheckDelay(START, START, false, true));
        assertEquals(TabLifecyclePolicy.CLOSE_AFTER_MS, TabLifecyclePolicy.nextCheckDelay(START, START, true, true));
        assertEquals(TabLifecyclePolicy.CLOSE_AFTER_MS - TabLifecyclePolicy.SUSPEND_AFTER_MS,
                TabLifecyclePolicy.nextCheckDelay(START, START + TabLifecyclePolicy.SUSPEND_AFTER_MS, false, true));
        assertEquals(1, TabLifecyclePolicy.nextCheckDelay(START, START + TabLifecyclePolicy.CLOSE_AFTER_MS, false, true));
        assertEquals(TabLifecyclePolicy.CLOSE_AFTER_MS, TabLifecyclePolicy.nextCheckDelay(START, START, false, false));
    }

    @Test public void unknownAndBackwardsClockAreSafe() {
        assertFalse(TabLifecyclePolicy.isExpired(0, START));
        assertFalse(TabLifecyclePolicy.shouldSuspend(0, START, false));
        assertFalse(TabLifecyclePolicy.isExpired(START, START - 1));
        assertFalse(TabLifecyclePolicy.shouldSuspend(START, START - 1, false));
    }
}

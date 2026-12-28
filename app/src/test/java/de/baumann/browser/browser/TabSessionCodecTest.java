package de.baumann.browser.browser;

import org.junit.Test;
import java.util.Arrays;
import java.util.List;
import static org.junit.Assert.*;

public class TabSessionCodecTest {
    @Test public void keepsPendingUrlWhenWebViewHasNotCommittedIt() {
        assertEquals("https://pending.test", TabSessionCodec.preferredUrl(null, "https://pending.test"));
        assertEquals("https://pending.test", TabSessionCodec.preferredUrl("", "https://pending.test"));
        assertEquals("https://current.test", TabSessionCodec.preferredUrl("https://current.test", "https://pending.test"));
    }

    @Test public void timestampsAndDuplicateUrlsRoundTrip() {
        List<TabSessionCodec.Entry> entries = Arrays.asList(
                new TabSessionCodec.Entry("https://example.com/a?x=1", 100),
                new TabSessionCodec.Entry("https://example.com/a?x=1", 200));
        List<TabSessionCodec.Entry> actual = TabSessionCodec.decode(TabSessionCodec.encode(entries), 999);
        assertEquals(2, actual.size());
        assertEquals(entries.get(0).url, actual.get(0).url);
        assertEquals(100, actual.get(0).lastUsed);
        assertEquals(200, actual.get(1).lastUsed);
    }

    @Test public void legacySessionsReceiveMigrationTime() {
        List<TabSessionCodec.Entry> json = TabSessionCodec.decode("[\"https://one.test\",\"https://two.test\"]", 900);
        assertEquals(2, json.size());
        assertEquals(900, json.get(0).lastUsed);
        List<TabSessionCodec.Entry> old = TabSessionCodec.decode("https://one.test‚‗‚https://two.test", 900);
        assertEquals(2, old.size());
        assertEquals("https://two.test", old.get(1).url);
    }

    @Test public void emptyAndInvalidTimestampsAreSafe() {
        assertTrue(TabSessionCodec.decode(null, 900).isEmpty());
        List<TabSessionCodec.Entry> entries = TabSessionCodec.decode("[{\"url\":\"https://one.test\",\"lastUsed\":0},{\"url\":\"\"}]", 900);
        assertEquals(1, entries.size());
        assertEquals(900, entries.get(0).lastUsed);
    }
}

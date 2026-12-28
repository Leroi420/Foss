package de.baumann.browser.browser;

import android.graphics.Bitmap;
import org.junit.After;
import org.junit.Test;
import static org.junit.Assert.*;

public class BrowserContainerTest {
    private static class FakeTab implements AlbumController {
        private final String url;
        FakeTab(String url) { this.url = url; }
        @Override public String getAlbumTitle() { return url; }
        @Override public String getAlbumUrl() { return url; }
        @Override public Bitmap getFavicon() { return null; }
        @Override public void activate() { }
        @Override public void deactivate() { }
    }

    @After public void cleanup() { BrowserContainer.clear(); }

    @Test public void replacingAndRestoringTabKeepsPositionAndOtherTabs() {
        FakeTab first = new FakeTab("first");
        FakeTab second = new FakeTab("second");
        FakeTab suspended = new FakeTab("suspended");
        FakeTab restored = new FakeTab("restored");
        BrowserContainer.add(first);
        BrowserContainer.add(second);
        assertTrue(BrowserContainer.replace(first, suspended));
        assertSame(suspended, BrowserContainer.get(0));
        assertSame(second, BrowserContainer.get(1));
        assertTrue(BrowserContainer.replace(suspended, restored));
        assertEquals(2, BrowserContainer.size());
        assertSame(restored, BrowserContainer.get(0));
        assertFalse(BrowserContainer.replace(first, suspended));
        BrowserContainer.remove(restored);
        assertSame(second, BrowserContainer.get(0));
    }
}

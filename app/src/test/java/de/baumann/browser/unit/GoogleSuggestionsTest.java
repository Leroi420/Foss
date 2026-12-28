package de.baumann.browser.unit;

import org.junit.Test;
import static org.junit.Assert.*;

public class GoogleSuggestionsTest {
    @Test public void encodesSearchAndSuggestionQueries() {
        assertEquals("https://www.google.com/search?q=caf%C3%A9+%26+tea%23x", GoogleSuggestions.searchUrl("café & tea#x"));
        assertEquals("https://suggestqueries.google.com/complete/search?client=firefox&q=a%2Bb", GoogleSuggestions.requestUrl("a+b"));
    }

    @Test public void onlySendsSearchTextNotPageUrlsOrEmailAddresses() {
        assertTrue(GoogleSuggestions.shouldRequest("android browser"));
        assertFalse(GoogleSuggestions.shouldRequest("a"));
        assertFalse(GoogleSuggestions.shouldRequest("https://example.com/secret"));
        assertFalse(GoogleSuggestions.shouldRequest("example.com"));
        assertFalse(GoogleSuggestions.shouldRequest("user@example.com"));
        assertFalse(GoogleSuggestions.shouldRequest("example.com/private"));
        assertFalse(GoogleSuggestions.shouldRequest("example.com?token=secret"));
        assertFalse(GoogleSuggestions.shouldRequest(null));
    }
}

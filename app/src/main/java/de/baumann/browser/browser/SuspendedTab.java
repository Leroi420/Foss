package de.baumann.browser.browser;

import android.graphics.Bitmap;
import android.os.Bundle;

/** In-memory snapshot of an inactive tab; no cookies or site storage are copied. */
public final class SuspendedTab implements AlbumController {
    private final String title;
    private final String url;
    private final Bundle state;
    private AlbumController predecessor;

    public SuspendedTab(String title, String url, Bundle state, AlbumController predecessor) {
        this.title = title;
        this.url = url;
        this.state = state;
        this.predecessor = predecessor;
    }
    @Override public String getAlbumTitle() { return title; }
    @Override public String getAlbumUrl() { return url; }
    @Override public Bitmap getFavicon() { return null; }
    @Override public void activate() { }
    @Override public void deactivate() { }
    public Bundle getState() { return state; }
    public AlbumController getPredecessor() { return predecessor; }
    public void setPredecessor(AlbumController predecessor) { this.predecessor = predecessor; }
}

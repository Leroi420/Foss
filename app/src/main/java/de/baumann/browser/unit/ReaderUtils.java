package de.baumann.browser.unit;

import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.Color;
import android.net.Uri;
import android.text.Html;
import android.view.View;

import androidx.annotation.ColorInt;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Locale;

import de.baumann.browser.R;
import de.baumann.browser.view.NinjaWebView;

public class ReaderUtils {

    private static String cachedReadabilityJs;
    private static final int READER_HIDE_TAG_KEY = 0x7F0A9911;

    private static String buildFaviconOrGlobeHtml(android.graphics.Bitmap favicon) {
        if (favicon != null && !favicon.isRecycled()) {
            try (java.io.ByteArrayOutputStream baos = new java.io.ByteArrayOutputStream()) {
                favicon.compress(android.graphics.Bitmap.CompressFormat.PNG, 90, baos);
                String base64 = android.util.Base64.encodeToString(baos.toByteArray(), android.util.Base64.NO_WRAP);
                return "<img src=\"data:image/png;base64," + base64 + "\" style=\"width: 15px; height: 15px; margin: 0; border: none; border-radius: 4px; background: #ffffff; padding: 1px; display: inline-block; flex-shrink: 0;\">";
            } catch (Exception ignored) {}
        }
        return "<svg width=\"15\" height=\"15\" viewBox=\"0 0 24 24\" fill=\"none\" stroke=\"currentColor\" stroke-width=\"2.2\" stroke-linecap=\"round\" stroke-linejoin=\"round\" style=\"flex-shrink: 0;\">" +
                "<circle cx=\"12\" cy=\"12\" r=\"10\"></circle>" +
                "<line x1=\"2\" y1=\"12\" x2=\"22\" y2=\"12\"></line>" +
                "<path d=\"M12 2a15.3 15.3 0 0 1 4 10 15.3 15.3 0 0 1-4 10 15.3 15.3 0 0 1-4-10 15.3 15.3 0 0 1 4-10z\"></path>" +
                "</svg>";
    }


    @SuppressLint("SetJavaScriptEnabled")
    private static void enableOverviewMode(final NinjaWebView webView, final String currentUrl) {
        enableOverviewModeInternal(webView, currentUrl, 0);
    }

    @SuppressLint("SetJavaScriptEnabled")
    private static void enableOverviewModeInternal(final NinjaWebView webView, final String currentUrl, final int attempt) {
        final boolean wasJsEnabled = webView.getSettings().getJavaScriptEnabled();
        if (!wasJsEnabled) {
            webView.getSettings().setJavaScriptEnabled(true);
        }

        String overviewJs = "(function() {" +
                "  try {" +
                "    if (document.documentElement.hasAttribute('data-foss-reader')) return 'ALREADY_READER';" +
                "    function abs(u) {" +
                "      if (!u || u.startsWith('data:') || u.startsWith('blob:')) return '';" +
                "      try { return new URL(u.trim(), window.location.href).href; } catch(e) { return ''; }" +
                "    }" +
                "    function isValidImg(u) {" +
                "      if (!u || !u.startsWith('http')) return false;" +
                "      if (/\\.(svg|gif)(\\?|#|$)/i.test(u)) return false;" +
                "      if (/1x1|spacer|pixel|blank|transparent|logo|icon|avatar|badge|emoji/i.test(u)) return false;" +
                "      if (u.indexOf('/14/') !== -1) return false;" +
                "      return true;" +
                "    }" +
                "    function fromSrcset(ss) {" +
                "      if (!ss) return '';" +
                "      var parts = ss.split(',');" +
                "      for (var i = parts.length - 1; i >= 0; i--) {" +
                "        var candidate = abs(parts[i].trim().split(/\\s+/)[0]);" +
                "        if (isValidImg(candidate)) return candidate;" +
                "      }" +
                "      return '';" +
                "    }" +
                "    function extractImgFromEl(root) {" +
                "      if (!root) return '';" +
                "      var allCandidates = [root];" +
                "      root.querySelectorAll('*').forEach(function(n) { allCandidates.push(n); });" +
                "      for (var c = 0; c < allCandidates.length; c++) {" +
                "        var el = allCandidates[c];" +
                "        var tag = el.tagName;" +
                "        if (tag === 'META' || tag === 'LINK') {" +
                "          var mUrl = abs(el.getAttribute('content') || el.getAttribute('href') || '');" +
                "          if (isValidImg(mUrl)) return mUrl;" +
                "        }" +
                "        if (tag === 'SOURCE' || tag === 'IMG') {" +
                "          var u = fromSrcset(el.getAttribute('data-srcset') || el.getAttribute('srcset') || '') ||" +
                "                  abs(el.getAttribute('data-src') || el.getAttribute('data-lazy-src') || el.getAttribute('data-original') || el.getAttribute('data-image') || el.currentSrc || el.src || '');" +
                "          if (isValidImg(u)) return u;" +
                "        }" +
                "        var attrBg = abs(el.getAttribute('data-bg') || el.getAttribute('data-background-image') || el.getAttribute('data-thumbnail-src') || '');" +
                "        if (isValidImg(attrBg)) return attrBg;" +
                "        var st = el.getAttribute('style') || '';" +
                "        if (st.indexOf('url(') !== -1) {" +
                "          var bm = st.match(/url\\([\"']?([^\"')]+)[\"']?\\)/i);" +
                "          if (bm) { var uBg = abs(bm[1]); if (isValidImg(uBg)) return uBg; }" +
                "        }" +
                "      }" +
                "      return '';" +
                "    }" +
                "    var linksByHref = {};" +
                "    document.querySelectorAll('a[href]').forEach(function(link) {" +
                "      if (!link.href || !link.href.startsWith('http')) return;" +
                "      var clean = link.href.split('#')[0];" +
                "      if (!linksByHref[clean]) linksByHref[clean] = [];" +
                "      linksByHref[clean].push(link);" +
                "    });" +
                "    var seen = {};" +
                "    var items = [];" +
                "    document.querySelectorAll('article a, .post a, [class*=\"teaser\"] a, h1 a, h2 a, h3 a, a h2, a h3').forEach(function(el) {" +
                "      if (el.closest('nav, footer, [role=\"navigation\"], [class*=\"menu\"], [class*=\"nav\"], [aria-hidden=\"true\"]')) return;" +
                "      if (el.closest('header') && !el.closest('article, main, .post, [class*=\"teaser\"]')) return;" +
                "      var a = el.tagName === 'A' ? el : el.closest('a');" +
                "      if (!a || !a.href || !a.href.startsWith('http')) return;" +
                "      var href = a.href.split('#')[0];" +
                "      if (seen[href] || href === window.location.href.split('#')[0]) return;" +
                "      var title = (el.textContent || a.textContent || '').replace(/\\s+/g, ' ').trim();" +
                "      if (title.length < 18 || title.length > 180) return;" +
                "      var lower = title.toLowerCase();" +
                "      if (/\\b(abo|newsletter|spenden|login|anmelden|registrieren|subscribe|sign in|donate|register)\\b/.test(lower)) return;" +
                "      seen[href] = true;" +
                "      var box = a.closest('article, .post, .post-outer, .hentry, [class*=\"teaser\"], [class*=\"card\"], [class*=\"story\"], li, section');" +
                "      var imgUrl = extractImgFromEl(box);" +
                "      if (!imgUrl && linksByHref[href]) {" +
                "        for (var li = 0; li < linksByHref[href].length && !imgUrl; li++) {" +
                "          var siblingLink = linksByHref[href][li];" +
                "          imgUrl = extractImgFromEl(siblingLink) || extractImgFromEl(siblingLink.parentElement);" +
                "        }" +
                "      }" +
                "      if (!imgUrl) {" +
                "        var p = a.parentElement;" +
                "        for (var depth = 0; depth < 5 && p && p.tagName !== 'BODY' && p.tagName !== 'MAIN'; depth++) {" +
                "          if (p.querySelectorAll('h1, h2, h3').length <= 1) {" +
                "            imgUrl = extractImgFromEl(p);" +
                "            if (imgUrl) break;" +
                "          }" +
                "          p = p.parentElement;" +
                "        }" +
                "      }" +
                "      var desc = '';" +
                "      var kicker = '';" +
                "      if (box) {" +
                "        var pEl = box.querySelector('p, .post-body, .snippet, [class*=\"text\"], [class*=\"shorttext\"]');" +
                "        if (pEl) {" +
                "          desc = (pEl.textContent || '').replace(/\\s+/g, ' ').trim();" +
                "          if (desc === title || desc.length < 25) desc = '';" +
                "          if (desc.length > 220) desc = desc.substring(0, 217) + '...';" +
                "        }" +
                "        var k = box.querySelector('[class*=\"kicker\"], [class*=\"dachzeile\"], [class*=\"topline\"], [class*=\"category\"], [class*=\"ressort\"], h4');" +
                "        if (k) {" +
                "          kicker = (k.textContent || '').replace(/\\s+/g, ' ').trim();" +
                "          if (kicker === title || kicker.length < 3 || kicker.length > 55) kicker = '';" +
                "        }" +
                "      }" +
                "      items.push({ title: title, url: href, desc: desc, kicker: kicker, img: imgUrl });" +
                "    });" +
                "    if (items.length < 4) return 'null';" +
                "    return JSON.stringify(items);" +
                "  } catch (e) { return 'null'; }" +
                "})();";
        webView.evaluateJavascript(overviewJs, value -> {
            if (!wasJsEnabled) {
                webView.getSettings().setJavaScriptEnabled(false);
            }
            try {
                if ("\"ALREADY_READER\"".equals(value)) {
                    restoreWebViewVisibility(webView);
                    return;
                }
                if (value == null || value.equals("null") || value.length() < 20) {
                    if (attempt < 1) {
                        webView.postDelayed(() -> enableOverviewModeInternal(webView, currentUrl, attempt + 1), 500);
                        return;
                    }
                    renderReaderErrorPage(webView, currentUrl, wasJsEnabled);
                    return;
                }
                String jsonStr = new JSONArray("[" + value + "]").getString(0);
                JSONArray arr = new JSONArray(jsonStr);

                boolean hasAnyImg = false;
                for (int i = 0; i < arr.length(); i++) {
                    if (!arr.getJSONObject(i).optString("img", "").isEmpty()) {
                        hasAnyImg = true;
                        break;
                    }
                }

                // Blogger / Postillon Fallback: Bilder direkt aus dem öffentlichen JSON-Feed nachladen
                if (!hasAnyImg && attempt == 0 && (currentUrl.contains("postillon") || currentUrl.contains("blogspot"))) {
                    if (!wasJsEnabled) webView.getSettings().setJavaScriptEnabled(true);
                    String feedJs = "(function(){" +
                            "var xhr=new XMLHttpRequest();" +
                            "xhr.open('GET','/feeds/posts/summary?alt=json&max-results=40',false);" +
                            "try{xhr.send();if(xhr.status===200){" +
                            "var d=JSON.parse(xhr.responseText);var map={};" +
                            "(d.feed.entry||[]).forEach(function(e){" +
                            "var u='';(e.link||[]).forEach(function(l){if(l.rel==='alternate')u=l.href;});" +
                            "var th=e.media$thumbnail?e.media$thumbnail.url:'';" +
                            "if(u&&th)map[u.replace(/^https?:/,'')]=th.replace(/\\/s\\d+(-c)?\\//,'/s800/').replace(/\\/w\\d+-h\\d+[^/]*\\//,'/w800/');" +
                            "});return JSON.stringify(map);}}catch(e){}return '{}';})();";
                    webView.evaluateJavascript(feedJs, mapVal -> {
                        if (!wasJsEnabled) webView.getSettings().setJavaScriptEnabled(false);
                        try {
                            String mapStr = new JSONArray("[" + mapVal + "]").getString(0);
                            JSONObject mapObj = new JSONObject(mapStr);
                            for (int i = 0; i < arr.length(); i++) {
                                JSONObject it = arr.getJSONObject(i);
                                String key = it.optString("url", "").replaceFirst("^https?:", "");
                                if (mapObj.has(key)) {
                                    it.put("img", mapObj.getString(key));
                                }
                            }
                        } catch (Exception ignored) {}
                        renderOverviewCards(webView, currentUrl, arr, wasJsEnabled);
                    });
                    return;
                }

                renderOverviewCards(webView, currentUrl, arr, wasJsEnabled);
            } catch (Exception e) {
                renderReaderErrorPage(webView, currentUrl, wasJsEnabled);
            }
        });
    }

    private static void renderOverviewCards(NinjaWebView webView, String currentUrl, JSONArray arr, boolean wasJsEnabled) {
        try {
            String host = "";
            try {
                String parsedHost = Uri.parse(currentUrl).getHost();
                if (parsedHost != null) host = Html.escapeHtml(parsedHost.replaceFirst("^www\\.", ""));
            } catch (Exception ignored) {}

            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < arr.length(); i++) {
                JSONObject item = arr.getJSONObject(i);
                String t = Html.escapeHtml(item.optString("title", ""));
                String u = Html.escapeHtml(item.optString("url", ""));
                String d = Html.escapeHtml(item.optString("desc", ""));
                String k = Html.escapeHtml(item.optString("kicker", ""));
                String img = Html.escapeHtml(item.optString("img", ""));

                sb.append("<a href=\"").append(u).append("\" style=\"display: block; text-decoration: none; color: inherit; margin: 1.2em 0;\">")
                        .append("<figure style=\"margin: 0; padding: 0; border-radius: 8px;\">");
                if (!img.isEmpty()) {
                    sb.append("<img referrerpolicy=\"no-referrer\" onerror=\"this.remove()\" src=\"").append(img)
                            .append("\" style=\"margin: 0; border: none; border-radius: 0; width: 100%; max-height: 220px; object-fit: cover;\">");
                }
                sb.append("<div style=\"padding: 15px 17px;\">");
                if (!k.isEmpty()) {
                    sb.append("<div style=\"font-size: 0.72em; font-weight: 700; text-transform: uppercase; letter-spacing: 0.05em; color: var(--accent); margin-bottom: 5px;\">")
                            .append(k).append("</div>");
                }
                sb.append("<h2 style=\"margin: 0 0 8px 0; font-size: 1.15em; line-height: 1.32; color: var(--text);\">").append(t).append("</h2>");
                if (!d.isEmpty()) {
                    sb.append("<p style=\"margin: 0; font-size: 0.92em; line-height: 1.52; color: var(--muted);\">").append(d).append("</p>");
                }
                sb.append("</div></figure></a>");
            }

            String articlesLabel = Html.escapeHtml(webView.getContext().getString(R.string.setting_reader_article));
            String pageTitle = Html.escapeHtml(webView.getTitle() != null ? webView.getTitle() : host);
            String finalHtml = buildReaderHtml(webView, pageTitle, host, arr.length(), sb.toString(), currentUrl)
                    .replaceFirst("<span class=\"meta-time\">.*?</span>",
                            "<span class=\"meta-time\">" + arr.length() + " " + articlesLabel + "</span>");

            writeHtmlToWebView(webView, finalHtml, wasJsEnabled);
        } catch (Exception e) {
            renderReaderErrorPage(webView, currentUrl, wasJsEnabled);
        }
    }

    @SuppressLint("SetJavaScriptEnabled")
    private static void renderReaderErrorPage(final NinjaWebView webView, final String currentUrl, final boolean wasJsEnabled) {
        if (webView == null) return;
        String host = "";
        try {
            String parsedHost = Uri.parse(currentUrl).getHost();
            if (parsedHost != null) host = Html.escapeHtml(parsedHost.replaceFirst("^www\\.", ""));
        } catch (Exception ignored) {}

        String pageTitle = Html.escapeHtml(webView.getTitle() != null && !webView.getTitle().isEmpty() ? webView.getTitle() : host);
        String errorText = Html.escapeHtml(webView.getContext().getString(R.string.setting_reader_error));
        String contentHtml = "<p style=\"color: var(--muted);\">" + errorText + "</p>";

        String finalHtml = buildReaderHtml(webView, pageTitle, host, 0, contentHtml, currentUrl)
                .replaceFirst("<span class=\"meta-dot\">&middot;</span>\\s*<span class=\"meta-time\">.*?</span>", "")
                .replaceFirst("<span class=\"meta-time\">.*?</span>", "");

        writeHtmlToWebView(webView, finalHtml, wasJsEnabled);
    }

    @SuppressLint("SetJavaScriptEnabled")
    private static void writeHtmlToWebView(final NinjaWebView webView, final String finalHtml, final boolean wasJsEnabled) {
        webView.setReaderMode();
        String escapedHtml = JSONObject.quote(finalHtml);
        String replaceJs = "(function() {" +
                "  document.open();" +
                "  document.write(" + escapedHtml + ");" +
                "  document.close();" +
                "  window.scrollTo(0, 0);" +
                "  return 'OK';" +
                "})();";

        if (!wasJsEnabled) {
            webView.getSettings().setJavaScriptEnabled(true);
        }
        webView.evaluateJavascript(replaceJs, v -> {
            if (!wasJsEnabled) {
                webView.getSettings().setJavaScriptEnabled(false);
            }
            webView.applyCustomSelectionStyle();
            webView.postDelayed(() -> restoreWebViewVisibility(webView), 280);
        });
    }

    @SuppressLint("SetJavaScriptEnabled")
    public static void enableReaderMode(final NinjaWebView webView, final String currentUrl) {
        if (webView == null || currentUrl == null || !currentUrl.startsWith("http")) {
            restoreWebViewVisibility(webView);
            return;
        }

        if (currentUrl.contains("no_reader=1")) {
            restoreWebViewVisibility(webView);
            return;
        }

        String path = Uri.parse(currentUrl).getPath();
        if (path == null || path.isEmpty() || path.equals("/")) {
            enableOverviewMode(webView, currentUrl);
            return;
        }

        final boolean wasJsEnabled = webView.getSettings().getJavaScriptEnabled();

        if (cachedReadabilityJs == null) {
            try {
                cachedReadabilityJs = loadReadabilityJs(webView.getContext());
            } catch (Exception e) {
                renderReaderErrorPage(webView, currentUrl, wasJsEnabled);
                return;
            }
        }

        if (!wasJsEnabled) {
            webView.getSettings().setJavaScriptEnabled(true);
        }

        String wrapperJs = buildExtractorJs(cachedReadabilityJs);

        webView.evaluateJavascript(wrapperJs, value -> {
            if (!wasJsEnabled) {
                webView.getSettings().setJavaScriptEnabled(false);
            }
            try {
                if ("\"ALREADY_READER\"".equals(value)) {
                    restoreWebViewVisibility(webView);
                    return;
                }
                if (value == null || value.equals("null") || value.length() < 20) {
                    renderReaderErrorPage(webView, currentUrl, wasJsEnabled);
                    return;
                }

                String jsonStr = new JSONArray("[" + value + "]").getString(0);
                JSONObject obj = new JSONObject(jsonStr);
                String title = obj.optString("title", "");
                String contentHtml = obj.optString("content", "");
                String plainText = obj.optString("text", "");

                if (plainText.trim().length() < 200) {
                    renderReaderErrorPage(webView, currentUrl, wasJsEnabled);
                    return;
                }

                contentHtml = contentHtml.replaceAll("(?is)<img\\b[^>]*(?:avatar|autor|author|profil|logo|icon|spacer|pixel|mail|envelope|clock|badge|emoji)[^>]*>", "");

                String host = "";
                try {
                    String parsedHost = Uri.parse(currentUrl).getHost();
                    if (parsedHost != null) {
                        host = Html.escapeHtml(parsedHost.replaceFirst("^www\\.", ""));
                    }
                } catch (Exception ignored) {}

                int words = plainText.trim().split("\\s+").length;
                int readTime = Math.max(1, Math.round(words / 200f));

                Uri parsedUri = Uri.parse(currentUrl);
                String scheme = parsedUri.getScheme() != null ? parsedUri.getScheme() : "https";
                String authority = parsedUri.getAuthority() != null ? parsedUri.getAuthority() : "";

                if (!authority.isEmpty()) {
                    String overviewUrl = Html.escapeHtml(scheme + "://" + authority + "/");
                    String displayHost = Html.escapeHtml(authority.replaceFirst("^www\\.", ""));

                    String bottomIconHtml = (webView.getFavicon() != null && !webView.getFavicon().isRecycled())
                            ? buildFaviconOrGlobeHtml(webView.getFavicon())
                            : "<svg width=\"15\" height=\"15\" viewBox=\"0 0 24 24\" fill=\"none\" stroke=\"currentColor\" stroke-width=\"2\" stroke-linecap=\"round\" stroke-linejoin=\"round\">" +
                              "<rect x=\"3\" y=\"3\" width=\"7\" height=\"7\"></rect>" +
                              "<rect x=\"14\" y=\"3\" width=\"7\" height=\"7\"></rect>" +
                              "<rect x=\"14\" y=\"14\" width=\"7\" height=\"7\"></rect>" +
                              "<rect x=\"3\" y=\"14\" width=\"7\" height=\"7\"></rect>" +
                              "</svg>";

                    String overviewBtn = "<div style=\"margin-top: 36px; padding-top: 24px; border-top: 1.5px solid var(--border); text-align: center;\">" +
                            "<a href=\"" + overviewUrl + "\" style=\"display: inline-flex; align-items: center; gap: 8px; " +
                            "background: var(--surface); color: var(--text); text-decoration: none; " +
                            "padding: 9px 16px; border-radius: 8px; font-size: 0.88em; font-weight: 600;\">" +
                            bottomIconHtml +
                            "<span>" + displayHost + "</span></a></div>";

                    contentHtml = contentHtml + overviewBtn;
                }

                String finalHtml = buildReaderHtml(webView, Html.escapeHtml(title), host, readTime, contentHtml, currentUrl);
                writeHtmlToWebView(webView, finalHtml, wasJsEnabled);
            } catch (Exception e) {
                renderReaderErrorPage(webView, currentUrl, wasJsEnabled);
            }
        });
    }

    public static void hideWebViewForReader(NinjaWebView webView, String url) {
        if (webView == null || url == null || !url.startsWith("http") || url.contains("no_reader=1")) {
            return;
        }
        HelperUtils.AppColors.init(webView.getContext());
        webView.setBackgroundColor(HelperUtils.AppColors.colorSurface);
        if (webView.getParent() instanceof View parent) {
            parent.setBackgroundColor(HelperUtils.AppColors.colorSurface);
        }
        webView.setVisibility(View.INVISIBLE);
        webView.setAlpha(0f);

        Object oldTask = webView.getTag(READER_HIDE_TAG_KEY);
        if (oldTask instanceof Runnable r) {
            webView.removeCallbacks(r);
        }

        Runnable fallbackTask = () -> {
            if (webView.getVisibility() != View.VISIBLE || webView.getAlpha() < 1f) {
                restoreWebViewVisibility(webView);
            }
        };
        webView.setTag(READER_HIDE_TAG_KEY, fallbackTask);
        webView.postDelayed(fallbackTask, 10000);
    }

    private static void restoreWebViewVisibility(NinjaWebView webView) {
        if (webView == null) return;
        Object oldTask = webView.getTag(READER_HIDE_TAG_KEY);
        if (oldTask instanceof Runnable r) {
            webView.removeCallbacks(r);
            webView.setTag(READER_HIDE_TAG_KEY, null);
        }
        webView.setVisibility(View.VISIBLE);
        webView.setAlpha(1f);
    }

    private static String buildExtractorJs(String readabilityCode) {
        return readabilityCode + "\n" +
                "(function() {" +
                "  try {" +
                "    if (document.documentElement.hasAttribute('data-foss-reader')) return 'ALREADY_READER';" +
                "    function toAbsUrl(u) {" +
                "      if (!u || u.startsWith('data:') || u.startsWith('blob:')) return '';" +
                "      try { return new URL(u.trim(), window.location.href).href; } catch(e) { return u; }" +
                "    }" +
                "    function normalizeImgKey(url) {" +
                "      var clean = url.split('?')[0].split('#')[0];" +
                "      clean = clean.replace(/_w\\d+[_-]r[\\d.]+.*(\\.[a-z0-9]+)$/i, '$1');" +
                "      clean = clean.replace(/[-_]\\d{2,4}x\\d{2,4}(\\.[a-z0-9]+)$/i, '$1');" +
                "      return clean;" +
                "    }" +
                "    function getImgWidthHint(url) {" +
                "      var m = url.match(/[_-]w(\\d+)/i) || url.match(/(\\d{3,4})x\\d{3,4}/);" +
                "      return m ? parseInt(m[1], 10) : 0;" +
                "    }" +
                "    function getBestFromSrcset(srcset) {" +
                "      if (!srcset) return '';" +
                "      var bestUrl = '';" +
                "      var maxW = -1;" +
                "      srcset.split(',').forEach(function(item) {" +
                "        var parts = item.trim().split(/\\s+/);" +
                "        var url = parts[0];" +
                "        if (!url || url.startsWith('data:')) return;" +
                "        var w = 0;" +
                "        if (parts[1] && parts[1].endsWith('w')) {" +
                "          w = parseInt(parts[1], 10) || 0;" +
                "        } else if (parts[1] && parts[1].endsWith('x')) {" +
                "          w = (parseFloat(parts[1]) || 1) * 1000;" +
                "        }" +
                "        if (w >= maxW) { maxW = w; bestUrl = url; }" +
                "      });" +
                "      return toAbsUrl(bestUrl);" +
                "    }" +
                "    document.querySelectorAll('img').forEach(function(im) {" +
                "      var live = im.currentSrc || im.src || '';" +
                "      if (live.startsWith('http')) {" +
                "        im.setAttribute('data-live-src', live);" +
                "        if (im.complete && im.naturalWidth > 10) {" +
                "          im.setAttribute('data-loaded-src', live);" +
                "        }" +
                "      }" +
                "      var rect = im.getBoundingClientRect();" +
                "      var isMath = im.className && im.className.indexOf('mwe-math') !== -1;" +
                "      if (!isMath) {" +
                "        var style = window.getComputedStyle(im);" +
                "        var isRound = style && (style.borderRadius === '50%' || parseFloat(style.borderRadius) >= Math.min(rect.width, rect.height) * 0.45);" +
                "        var inAuthorBox = im.closest('[class*=\"author\"], [class*=\"autor\"], [class*=\"writer\"], [class*=\"journalist\"], [class*=\"byline\"], [class*=\"avatar\"], [class*=\"profile\"], [rel=\"author\"], [itemprop=\"author\"]');" +
                "        if (inAuthorBox || (isRound && rect.width > 0 && rect.width < 160) || (rect.width > 0 && rect.height > 0 && rect.width < 110 && rect.height < 110)) {" +
                "          im.setAttribute('data-is-icon', '1');" +
                "        }" +
                "      }" +
                "    });" +
                "    document.querySelectorAll('svg').forEach(function(sv) {" +
                "      var rect = sv.getBoundingClientRect();" +
                "      if ((rect.width > 0 && rect.width < 80) || (rect.height > 0 && rect.height < 80) || sv.getAttribute('aria-hidden') === 'true') {" +
                "        sv.setAttribute('data-is-icon', '1');" +
                "      }" +
                "    });" +
                "    var heroImgUrl = '';" +
                "    var ogImg = document.querySelector('meta[property=\"og:image\"], meta[property=\"og:image:secure_url\"], meta[name=\"twitter:image\"]');" +
                "    if (ogImg && ogImg.content) {" +
                "      heroImgUrl = toAbsUrl(ogImg.content);" +
                "    }" +
                "    var docClone = document.implementation.createHTMLDocument(document.title);" +
                "    docClone.body.innerHTML = document.body.innerHTML;" +
                "    docClone.querySelectorAll('[data-is-icon=\"1\"], svg').forEach(function(el) {" +
                "      if (el.tagName && el.tagName.toLowerCase() === 'svg') {" +
                "        var vb = (el.getAttribute('viewBox') || '').split(/[\\s,]+/);" +
                "        var vbW = vb.length === 4 ? parseFloat(vb[2]) : 0;" +
                "        var vbH = vb.length === 4 ? parseFloat(vb[3]) : 0;" +
                "        var w = parseFloat(el.getAttribute('width') || '0');" +
                "        var h = parseFloat(el.getAttribute('height') || '0');" +
                "        if (el.getAttribute('data-is-icon') === '1' || (w > 0 && w < 80) || (h > 0 && h < 80) || (vbW > 0 && vbW <= 64 && vbH <= 64) || el.closest('a, button, span, p, time, .meta, [class*=\"icon\"], [class*=\"meta\"], [class*=\"time\"], [class*=\"read\"]')) {" +
                "          el.remove();" +
                "          return;" +
                "        }" +
                "      } else {" +
                "        el.remove();" +
                "      }" +
                "    });" +
                "    docClone.querySelectorAll('script, style, iframe, noscript').forEach(function(el) {" +
                "      if (el.tagName === 'NOSCRIPT') {" +
                "        var tmp = document.createElement('div');" +
                "        tmp.innerHTML = el.textContent || el.innerHTML;" +
                "        var nsImg = tmp.querySelector('img');" +
                "        if (nsImg) {" +
                "          var prevImg = el.previousElementSibling;" +
                "          if (prevImg && prevImg.tagName === 'IMG' && (!prevImg.getAttribute('src') || prevImg.getAttribute('src').startsWith('data:'))) {" +
                "            prevImg.remove();" +
                "          }" +
                "          el.parentNode.replaceChild(nsImg, el);" +
                "          return;" +
                "        }" +
                "      }" +
                "      el.remove();" +
                "    });" +
                "    docClone.querySelectorAll('[hidden], .collapsible-block, [style*=\"display: none\"], [style*=\"display:none\"]').forEach(function(el) {" +
                "      el.removeAttribute('hidden');" +
                "      el.style.display = 'block';" +
                "    });" +
                "    docClone.querySelectorAll('details').forEach(function(d) { d.setAttribute('open', 'true'); });" +
                "    docClone.querySelectorAll('[class*=\"quote\"], [class*=\"zitat\"], [class*=\"pullquote\"], [class*=\"citation\"]').forEach(function(el) {" +
                "      if (el.tagName.toLowerCase() !== 'blockquote' && !el.closest('blockquote') && !el.querySelector('[class*=\"quote\"], [class*=\"zitat\"], [class*=\"pullquote\"], [class*=\"citation\"]')) {" +
                "        var bq = document.createElement('blockquote');" +
                "        bq.innerHTML = el.innerHTML;" +
                "        bq.querySelectorAll('i, svg, [class*=\"icon\"], [aria-hidden=\"true\"]').forEach(function(ic) { ic.remove(); });" +
                "        var cleanText = bq.textContent.replace(/[\\uE000-\\uF8FF\\s]/g, '');" +
                "        if (cleanText.length > 0) { el.parentNode.replaceChild(bq, el); } else { el.remove(); }" +
                "      }" +
                "    });" +
                "    docClone.querySelectorAll('blockquote').forEach(function(bq) {" +
                "      var cleanText = bq.textContent.replace(/[\\uE000-\\uF8FF\\s]/g, '');" +
                "      if (cleanText.length === 0) bq.remove();" +
                "    });" +
                "    docClone.querySelectorAll('blockquote + blockquote').forEach(function(secondBq) {" +
                "      var prev = secondBq.previousElementSibling;" +
                "      if (prev && prev.tagName.toLowerCase() === 'blockquote') {" +
                "        var p = document.createElement('p');" +
                "        p.style.fontStyle = 'normal'; p.style.fontSize = '0.88em'; p.style.marginTop = '8px';" +
                "        p.innerHTML = secondBq.innerHTML;" +
                "        prev.appendChild(p);" +
                "        secondBq.remove();" +
                "      }" +
                "    });" +
                "    docClone.querySelectorAll('[class*=\"infobox\"], [class*=\"info-box\"], [class*=\"factbox\"], [class*=\"hintergrund\"]').forEach(function(el) {" +
                "      if (el.tagName.toLowerCase() !== 'aside' && !el.closest('aside') && el.closest('article, main')) {" +
                "        var aside = document.createElement('aside');" +
                "        aside.innerHTML = el.innerHTML;" +
                "        if (aside.textContent.trim().length > 20) {" +
                "          el.parentNode.replaceChild(aside, el);" +
                "        }" +
                "      }" +
                "    });" +
                "    docClone.querySelectorAll('nav, footer, aside, [role=\"navigation\"], [role=\"banner\"], [id*=\"comment\"], [class*=\"comment\"], [class*=\"social\"], [class*=\"share\"], [class*=\"byline\"], [class*=\"breadcrumb\"], .reflist, .references, .navbox, .catlinks, .mw-editsection, #toc, .toc').forEach(function(el) { if (!el.closest('article, main, .mw-parser-output')) el.remove(); });" +
                "    docClone.querySelectorAll('section[class*=\"teaser\"], ul[class*=\"teaser\"], div[class*=\"teaser\"], [class*=\"teaser-list\"], [class*=\"teaserlist\"], [class*=\"related\"], [class*=\"more-topics\"], [class*=\"mehr-zum-thema\"], [class*=\"further\"], [class*=\"recommend\"], [data-area*=\"related\"], [data-area*=\"teaser\"]').forEach(function(el) {" +
                "      if (el.querySelectorAll('a').length >= 2) el.remove();" +
                "    });" +
                "    docClone.querySelectorAll('h1, h2, h3, h4, h5, p, div, span, strong, header').forEach(function(h) {" +
                "      var txt = (h.textContent || '').replace(/\\s+/g, ' ').trim().toLowerCase().replace(/:$/, '');" +
                "      if (txt === 'mehr zum thema' || txt === 'zum thema' || txt === 'verwandte artikel' || txt === 'lesetipps' || txt === 'mehr aus dem ressort' || txt === 'weitere artikel' || txt === 'related articles' || txt === 'related' || txt === 'more on this' || txt === 'read more' || txt === 'recommended') {" +
                "        var box = h.closest('section, aside, ul, ol, [class*=\"teaser\"], [class*=\"related\"], [class*=\"topic\"], [class*=\"box\"], [class*=\"block\"]');" +
                "        if (box && box.tagName.toLowerCase() !== 'article' && box.tagName.toLowerCase() !== 'main' && box.querySelectorAll('p').length < 8) {" +
                "          box.remove();" +
                "          return;" +
                "        }" +
                "        var cur = h;" +
                "        while (cur.parentElement && cur.parentElement.tagName.toLowerCase() !== 'article' && cur.parentElement.tagName.toLowerCase() !== 'main' && cur.parentElement.textContent.trim().toLowerCase().replace(/:$/, '') === txt) {" +
                "          cur = cur.parentElement;" +
                "        }" +
                "        var sib = cur.nextElementSibling;" +
                "        var removedCount = 0;" +
                "        while (sib && removedCount < 6) {" +
                "          var nextSib = sib.nextElementSibling;" +
                "          var linkCount = sib.querySelectorAll('a').length;" +
                "          var isTeaserTag = /^(article|ul|ol|li|section|aside)$/i.test(sib.tagName) || /teaser|related|article|card|item|link/i.test(sib.className || '');" +
                "          if (isTeaserTag && linkCount >= 1) {" +
                "            sib.remove();" +
                "            removedCount++;" +
                "            sib = nextSib;" +
                "          } else {" +
                "            break;" +
                "          }" +
                "        }" +
                "        cur.remove();" +
                "      }" +
                "    });" +
                "    docClone.querySelectorAll('picture').forEach(function(pic) {" +
                "      var im = pic.querySelector('img') || docClone.createElement('img');" +
                "      var best = toAbsUrl(im.getAttribute('data-loaded-src') || '');" +
                "      if (!best) {" +
                "        pic.querySelectorAll('source').forEach(function(s) {" +
                "          var cand = getBestFromSrcset(s.getAttribute('data-srcset') || s.getAttribute('srcset') || '');" +
                "          if (!cand) cand = toAbsUrl(s.getAttribute('data-src') || s.getAttribute('data-lazy') || s.getAttribute('src') || '');" +
                "          if (cand && (!best || cand.indexOf('992') !== -1 || cand.indexOf('1280') !== -1 || cand.indexOf('1920') !== -1 || cand.indexOf('960') !== -1)) {" +
                "            best = cand;" +
                "          }" +
                "        });" +
                "      }" +
                "      if (!best) best = toAbsUrl(im.getAttribute('data-live-src') || '');" +
                "      if (best) im.setAttribute('src', best);" +
                "      pic.parentNode.replaceChild(im, pic);" +
                "    });" +
                "    docClone.querySelectorAll('a[href] img').forEach(function(img) {" +
                "      var parentA = img.closest('a');" +
                "      if (parentA) {" +
                "        var linkHref = toAbsUrl(parentA.getAttribute('href') || '');" +
                "        if (/\\.(jpe?g|png|webp)(\\?|$)/i.test(linkHref) || linkHref.indexOf('googleusercontent.com') !== -1) {" +
                "          if (!img.getAttribute('data-full-src')) {" +
                "            img.setAttribute('data-full-src', linkHref);" +
                "          }" +
                "        }" +
                "      }" +
                "    });" +
                "    docClone.querySelectorAll('img').forEach(function(img) {" +
                "      var isMath = img.className && img.className.indexOf('mwe-math') !== -1;" +
                "      if (!isMath) {" +
                "        var w = parseInt(img.getAttribute('width') || '0', 10);" +
                "        var h = parseInt(img.getAttribute('height') || '0', 10);" +
                "        if ((w > 0 && w < 110) || (h > 0 && h < 110)) { img.remove(); return; }" +
                "        if (img.closest('[class*=\"author\"], [class*=\"autor\"], [class*=\"writer\"], [class*=\"byline\"], [class*=\"avatar\"], [rel=\"author\"], [itemprop=\"author\"]')) { img.remove(); return; }" +
                "        var metaStr = ((img.className || '') + ' ' + (img.id || '') + ' ' + (img.getAttribute('alt') || '')).toLowerCase();" +
                "        if (/\\b(icon|logo|avatar|autor|author|profil|profile|portrait|headshot|badge|emoji|symbol|mail|envelope|clock|teaser-icon)\\b/.test(metaStr)) { img.remove(); return; }" +
                "      }" +
                "      var bestSrc = toAbsUrl(img.getAttribute('data-loaded-src') || '');" +
                "      if (!bestSrc) {" +
                "        bestSrc = getBestFromSrcset(img.getAttribute('data-srcset') || img.getAttribute('data-original-set') || img.getAttribute('srcset') || '');" +
                "      }" +
                "      if (!bestSrc) {" +
                "        var lazyAttrs = ['data-full-src', 'data-src-orig', 'data-original', 'data-lazy-src', 'data-lazy', 'data-src', 'data-url', 'data-echo', 'data-image', 'data-src-desktop', 'data-src-mobile', 'data-highres', 'data-live-src'];" +
                "        for (var i = 0; i < lazyAttrs.length; i++) {" +
                "          var val = toAbsUrl(img.getAttribute(lazyAttrs[i]));" +
                "          if (val) { bestSrc = val; break; }" +
                "        }" +
                "      }" +
                "      if (!bestSrc) bestSrc = toAbsUrl(img.getAttribute('src') || '');" +
                "      if (!bestSrc || bestSrc.indexOf('1x1') !== -1 || bestSrc.indexOf('spacer') !== -1 || bestSrc.indexOf('pixel') !== -1) { img.remove(); return; }" +
                "      if (!isMath && /\\.svg(\\?|#|$)/i.test(bestSrc)) { img.remove(); return; }" +
                "      if (!isMath && /\\/(avatar|author|autor|profil|profile|user|authors|autoren)\\//i.test(bestSrc)) { img.remove(); return; }" +
                "      img.setAttribute('src', bestSrc);" +
                "      if (isMath) {" +
                "        img.setAttribute('data-inline', '1');" +
                "      }" +
                "      img.removeAttribute('width'); img.removeAttribute('height'); img.removeAttribute('style');" +
                "      img.removeAttribute('srcset'); img.removeAttribute('data-srcset'); img.removeAttribute('loading');" +
                "    });" +
                "    var article = new Readability(docClone).parse();" +
                "    if (!article) return 'null';" +
                "    var cleanDiv = document.createElement('div');" +
                "    cleanDiv.innerHTML = (article.content || '').replace(/[\\uE000-\\uF8FF]/g, '');" +
                "    var seenImgs = {};" +
                "    cleanDiv.querySelectorAll('img').forEach(function(img) {" +
                "      var s = img.getAttribute('src') || '';" +
                "      if (!s || s.startsWith('data:')) { img.remove(); return; }" +
                "      var key = normalizeImgKey(s);" +
                "      var wHint = getImgWidthHint(s);" +
                "      if (seenImgs[key]) {" +
                "        if (wHint > seenImgs[key].w) {" +
                "          seenImgs[key].el.setAttribute('src', s);" +
                "          seenImgs[key].w = wHint;" +
                "        }" +
                "        var fig = img.closest('figure');" +
                "        img.remove();" +
                "        if (fig && !fig.querySelector('img')) fig.remove();" +
                "        return;" +
                "      }" +
                "      seenImgs[key] = { el: img, w: wHint };" +
                "      img.setAttribute('referrerpolicy', 'no-referrer');" +
                "      img.setAttribute('onerror', \"if(!this.dataset.retried && this.src.indexOf('?')!==-1){this.dataset.retried='1';this.src=this.src.split('?')[0];}else{this.classList.add('img-broken');}\");" +
                "      if (img.getAttribute('data-inline') === '1') {" +
                "        img.className = 'reader-inline-img';" +
                "      } else {" +
                "        img.className = 'reader-full-img';" +
                "      }" +
                "    });" +
                "    cleanDiv.querySelectorAll('h1, h2, h3, h4, h5, p, ul, ol').forEach(function(block) {" +
                "      if (block.querySelector('img, pre, code')) return;" +
                "      var totalText = block.textContent.replace(/\\s+/g, ' ').trim();" +
                "      if (totalText.length === 0) { block.remove(); return; }" +
                "      var lower = totalText.toLowerCase().replace(/:$/, '');" +
                "      if (lower === 'mehr zum thema' || lower === 'zum thema' || lower === 'verwandte artikel' || lower === 'lesetipps' || lower === 'weitere artikel' || lower === 'related articles' || lower === 'related' || lower === 'more on this' || lower === 'read more' || lower === 'recommended') {" +
                "        block.remove(); return;" +
                "      }" +
                "      var linkText = '';" +
                "      block.querySelectorAll('a').forEach(function(a) { linkText += a.textContent.replace(/\\s+/g, ' ').trim(); });" +
                "      if (linkText.length > 0 && (linkText.length / totalText.length) > 0.85) { block.remove(); }" +
                "    });" +
                "    var finalContent = cleanDiv.innerHTML;" +
                "    if (heroImgUrl && finalContent.indexOf('<img') === -1) {" +
                "      finalContent = '<figure><img referrerpolicy=\"no-referrer\" class=\"reader-full-img\" onerror=\"this.classList.add(\\'img-broken\\')\" src=\"' + heroImgUrl + '\"></figure>' + finalContent;" +
                "    }" +
                "    return JSON.stringify({ title: article.title || '', content: finalContent, text: article.textContent || '' });" +
                "  } catch (e) {" +
                "    return 'null';" +
                "  }" +
                "})();";
    }

    private static String loadReadabilityJs(Context context) throws Exception {
        try (InputStream is = context.getAssets().open("Readability.js");
             BufferedReader reader = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8))) {
            StringBuilder sb = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) {
                sb.append(line).append('\n');
            }
            return sb.toString();
        }
    }

    private static String toCssHex(@ColorInt int color) {
        return String.format(Locale.US, "#%06X", (0xFFFFFF & color));
    }

    private static String toCssRgba(@ColorInt int color) {
        return String.format(Locale.US, "rgba(%d, %d, %d, %.2f)",
                Color.red(color), Color.green(color), Color.blue(color), (float) 0.24);
    }

    private static String buildReaderHtml(NinjaWebView webView, String title, String host, int readTime, String content, String currentUrl) {
        Context context = webView != null ? webView.getContext() : null;
        if (context != null) {
            HelperUtils.AppColors.init(context);
        }

        String bg = toCssHex(HelperUtils.AppColors.colorSurface);
        String surface = toCssHex(HelperUtils.AppColors.colorSurfaceContainerHighest);
        String card = toCssHex(HelperUtils.AppColors.colorSurfaceContainerLow);
        String text = toCssHex(HelperUtils.AppColors.colorOnSurface);
        String muted = toCssHex(HelperUtils.AppColors.colorOnSurfaceVariant);
        String accent = toCssHex(HelperUtils.AppColors.colorSecondary);
        String border = toCssHex(HelperUtils.AppColors.colorOutlineVariant);
        String selection = toCssRgba(HelperUtils.AppColors.colorPrimary);

        String faviconHtml = buildFaviconOrGlobeHtml(webView != null ? webView.getFavicon() : null);

        String clockSvg = "<svg width=\"12\" height=\"12\" viewBox=\"0 0 24 24\" fill=\"none\" stroke=\"currentColor\" stroke-width=\"2.4\" stroke-linecap=\"round\" stroke-linejoin=\"round\" style=\"margin-right: 4px; flex-shrink: 0;\">" +
                "<circle cx=\"12\" cy=\"12\" r=\"10\"></circle>" +
                "<polyline points=\"12 6 12 12 16 14\"></polyline>" +
                "</svg>";
        String readTimeSpan = "<span class=\"meta-time\">" + clockSvg + readTime + " min</span>";
        String metaLine = host.isEmpty()
                ? faviconHtml + " " + readTimeSpan
                : faviconHtml + " <span class=\"meta-host\">" + host + "</span> <span class=\"meta-dot\">&middot;</span> " + readTimeSpan;

        String base = currentUrl.split("#")[0];
        String originalUrl = Html.escapeHtml(base + (base.contains("?") ? "&" : "?") + "no_reader=1");
        String reloadUrl = Html.escapeHtml(currentUrl);

        String origLabel = context != null
                ? Html.escapeHtml(context.getString(R.string.setting_reader_orig))
                : "Original site";
        String reloadLabel = context != null
                ? Html.escapeHtml(context.getString(R.string.menu_reload))
                : "Reload";

        String externalIconSvg = "<svg width=\"14\" height=\"14\" viewBox=\"0 0 24 24\" fill=\"none\" stroke=\"currentColor\" stroke-width=\"2.2\" stroke-linecap=\"round\" stroke-linejoin=\"round\" style=\"flex-shrink: 0;\">" +
                "<path d=\"M18 13v6a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2V8a2 2 0 0 1 2-2h6\"></path>" +
                "<polyline points=\"15 3 21 3 21 9\"></polyline>" +
                "<line x1=\"10\" y1=\"14\" x2=\"21\" y2=\"3\"></line>" +
                "</svg>";

        String reloadIconSvg = "<svg width=\"14\" height=\"14\" viewBox=\"0 0 24 24\" fill=\"none\" stroke=\"currentColor\" stroke-width=\"2.2\" stroke-linecap=\"round\" stroke-linejoin=\"round\" style=\"flex-shrink: 0;\">" +
                "<polyline points=\"23 4 23 10 17 10\"></polyline>" +
                "<path d=\"M20.49 15a9 9 0 1 1-2.12-9.36L23 10\"></path>" +
                "</svg>";

        String topActionBar = "<div class=\"top-actions\">" +
                "<a href=\"" + originalUrl + "\" class=\"top-btn\">" + externalIconSvg + "<span>" + origLabel + "</span></a>" +
                "<a href=\"" + reloadUrl + "\" class=\"top-btn\">" + reloadIconSvg + "<span>" + reloadLabel + "</span></a>" +
                "</div>";

        return "<!DOCTYPE html>" +
                "<html data-foss-reader=\"1\">" +
                "<head>" +
                "  <meta charset=\"utf-8\">" +
                "  <base href=\"" + Html.escapeHtml(currentUrl) + "\">" +
                "  <title>" + title + "</title>" +
                "  <meta name=\"viewport\" content=\"width=device-width, initial-scale=1.0\">" +
                "  <meta name=\"color-scheme\" content=\"light dark\">" +
                "  <meta http-equiv=\"Content-Security-Policy\" content=\"default-src 'none'; img-src * data: blob: http: https:; style-src 'unsafe-inline';\">" +
                "  <style>" +
                "    :root {" +
                "      --bg: " + bg + "; --surface: " + surface + "; --card: " + card + ";" +
                "      --text: " + text + "; --muted: " + muted + "; --accent: " + accent + ";" +
                "      --border: " + border + "; --selection: " + selection + ";" +
                "    }" +
                "    * { box-sizing: border-box; -webkit-tap-highlight-color: var(--selection); }" +
                "    ::selection { background: var(--selection); }" +
                "    body {" +
                "      max-width: 62ch; margin: 0 auto; padding: 20px 18px 72px 18px;" +
                "      font-family: -apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, Helvetica, Arial, sans-serif;" +
                "      font-size: 17.5px; line-height: 1.66; color: var(--text);" +
                "      background-color: var(--bg); word-wrap: break-word;" +
                "      -webkit-font-smoothing: antialiased;" +
                "    }" +
                "    .top-actions {" +
                "      display: flex; flex-wrap: wrap; align-items: center; gap: 8px;" +
                "      margin-bottom: 16px;" +
                "    }" +
                "    .top-btn {" +
                "      display: inline-flex; align-items: center; gap: 6px;" +
                "      background: var(--card); color: var(--muted);" +
                "      border: 1px solid var(--border); text-decoration: none;" +
                "      padding: 6px 12px; border-radius: 8px;" +
                "      font-size: 0.80em; font-weight: 600;" +
                "    }" +
                "    .article-header {" +
                "      padding-bottom: 18px; margin-bottom: 22px;" +
                "      border-bottom: 1.5px solid var(--border);" +
                "    }" +
                "    .meta {" +
                "      display: inline-flex; flex-wrap: wrap; align-items: center; gap: 5px 8px;" +
                "      background-color: var(--surface); padding: 8px 13px;" +
                "      border-radius: 8px; font-size: 0.74em; line-height: 1.4;" +
                "      text-transform: uppercase; letter-spacing: 0.05em;" +
                "      color: var(--text); font-weight: 700; margin-bottom: 14px;" +
                "      max-width: 100%;" +
                "    }" +
                "    .meta-host {" +
                "      overflow-wrap: anywhere; word-break: break-word;" +
                "    }" +
                "    .meta-dot {" +
                "      color: var(--muted);" +
                "    }" +
                "    .meta-time {" +
                "      white-space: nowrap; display: inline-flex; align-items: center;" +
                "      color: var(--accent);" +
                "    }" +
                "    h1 {" +
                "      font-size: 1.50em; line-height: 1.24; font-weight: 800;" +
                "      letter-spacing: -0.015em; color: var(--text); margin: 0;" +
                "    }" +
                "    .article-header + p {" +
                "      font-size: 1.05em; line-height: 1.60; font-weight: 500;" +
                "      color: var(--text); margin-bottom: 1.3em;" +
                "    }" +
                "    h2 {" +
                "      font-size: 1.18em; line-height: 1.32; font-weight: 700;" +
                "      letter-spacing: -0.01em; color: var(--accent); margin: 1.7em 0 0.5em 0;" +
                "    }" +
                "    h3, h4 {" +
                "      font-size: 1.05em; line-height: 1.38; font-weight: 700;" +
                "      color: var(--text); margin: 1.4em 0 0.45em 0;" +
                "    }" +
                "    p { margin: 0 0 1.2em 0; }" +
                "    a {" +
                "      color: var(--accent); text-decoration: underline;" +
                "      text-decoration-thickness: 1.5px; text-underline-offset: 3px;" +
                "      overflow-wrap: anywhere;" +
                "    }" +
                "    ul, ol {" +
                "      margin: 1.4em 0; padding: 13px 16px 13px 32px;" +
                "      background: var(--card); border-radius: 8px;" +
                "      border: 1px solid var(--border);" +
                "    }" +
                "    li { margin-bottom: 0.45em; }" +
                "    li:last-child { margin-bottom: 0; }" +
                "    li::marker { color: var(--accent); font-weight: 700; }" +
                "    aside {" +
                "      margin: 1.6em 0; padding: 15px 16px;" +
                "      background: var(--card); border-radius: 8px;" +
                "      border: 1px solid var(--border);" +
                "      border-top: 3.5px solid var(--accent);" +
                "      font-size: 0.95em;" +
                "    }" +
                "    aside > *:first-child { margin-top: 0; }" +
                "    aside > *:last-child { margin-bottom: 0; }" +
                "    figure {" +
                "      margin: 1.6em 0 2.1em 0; padding: 0; background: var(--card);" +
                "      border-radius: 8px; border: 1px solid var(--border);" +
                "      overflow: hidden; display: flex; flex-direction: column;" +
                "    }" +
                "    figure * {" +
                "      margin-top: 0 !important; margin-bottom: 0 !important;" +
                "    }" +
                "    figure *:empty:not(img) {" +
                "      display: none !important;" +
                "    }" +
                "    figcaption {" +
                "      font-size: 0.80em; line-height: 1.45; color: var(--muted);" +
                "      padding: 10px 14px 12px 14px; text-align: left;" +
                "      border-top: 1px solid var(--border);" +
                "    }" +
                "    figcaption small, figcaption cite, figcaption span:last-child {" +
                "      display: block; margin-top: 4px !important;" +
                "      font-size: 0.92em; opacity: 0.82;" +
                "    }" +
                "    figcaption:empty { display: none !important; }" +
                "    img {" +
                "      width: 100%; max-width: 100%; height: auto;" +
                "      border-radius: 8px; border: 1px solid var(--border);" +
                "      margin: 1.6em auto 2.1em auto; display: block;" +
                "      font-size: 0.78em; line-height: 1.45; font-style: italic;" +
                "      color: var(--muted); opacity: 0.88;" +
                "      padding: 0;" +
                "    }" +
                "    figure img {" +
                "      margin: 0 !important; border: none !important; border-radius: 0 !important;" +
                "      width: 100%; display: block; padding: 0 !important;" +
                "    }" +
                "    img.reader-inline-img {" +
                "      max-width: 100%; width: auto; height: auto;" +
                "      vertical-align: middle; border: none; border-radius: 0; margin: 0 2px; display: inline-block;" +
                "      padding: 0 !important; opacity: 1;" +
                "    }" +
                "    img.img-broken {" +
                "      display: none !important;" +
                "    }" +
                "    blockquote {" +
                "      position: relative; margin: 1.6em 0; padding: 14px 18px;" +
                "      background: var(--card); border-left: 4px solid var(--accent);" +
                "      border-radius: 0 8px 8px 0; font-style: italic; color: var(--text);" +
                "    }" +
                "    blockquote blockquote { margin: 0; padding: 0; border-left: none; background: transparent; }" +
                "    blockquote p:last-child { margin-bottom: 0; }" +
                "    q { font-style: italic; color: var(--muted); }" +
                "    code {" +
                "      font-family: ui-monospace, SFMono-Regular, Menlo, Consolas, monospace;" +
                "      font-size: 0.86em; background: var(--surface);" +
                "      padding: 2px 6px; border-radius: 6px; color: var(--text);" +
                "    }" +
                "    pre {" +
                "      margin: 1.5em 0; padding: 13px 15px; background: var(--card);" +
                "      border: 1px solid var(--border); border-radius: 8px;" +
                "      overflow-x: auto; line-height: 1.45;" +
                "    }" +
                "    pre code { background: transparent; padding: 0; font-size: 0.84em; }" +
                "    details {" +
                "      margin: 1.4em 0; padding: 12px 15px; background: var(--card);" +
                "      border: 1px solid var(--border); border-radius: 8px;" +
                "    }" +
                "    summary {" +
                "      font-weight: 700; color: var(--accent); cursor: pointer;" +
                "    }" +
                "    hr {" +
                "      border: none; height: 1.5px; background: var(--border);" +
                "      margin: 2em auto; width: 40%;" +
                "    }" +
                "    table {" +
                "      width: 100%; border-collapse: collapse; margin: 1.5em 0; font-size: 0.88em;" +
                "      background: var(--card); border-radius: 8px; overflow: hidden;" +
                "      display: block; overflow-x: auto;" +
                "    }" +
                "    th { background: var(--surface); color: var(--text); font-weight: 700; }" +
                "    th, td { border: 1px solid var(--border); padding: 9px 11px; text-align: left; }" +
                "  </style>" +
                "</head>" +
                "<body>" +
                topActionBar +
                "  <div class=\"article-header\">" +
                "    <div class=\"meta\">" + metaLine + "</div>" +
                "    <h1>" + title + "</h1>" +
                "  </div>" +
                content +
                "</body>" +
                "</html>";
    }
}

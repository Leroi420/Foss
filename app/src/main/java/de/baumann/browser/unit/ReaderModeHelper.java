package de.baumann.browser.unit;

import android.annotation.SuppressLint;
import android.content.Context;
import android.net.Uri;
import android.text.Html;
import android.view.View;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;

import de.baumann.browser.view.NinjaWebView;

public class ReaderModeHelper {

    private static String cachedReadabilityJs;

    @SuppressLint("SetJavaScriptEnabled")
    public static void enableReaderMode(final NinjaWebView webView, final String currentUrl) {
        if (webView == null || currentUrl == null || !currentUrl.startsWith("http")) {
            restoreWebViewVisibility(webView);
            return;
        }

        if (cachedReadabilityJs == null) {
            try {
                cachedReadabilityJs = loadReadabilityJs(webView.getContext());
            } catch (Exception e) {
                restoreWebViewVisibility(webView);
                Toast.makeText(webView.getContext(), "Readability.js nicht gefunden", Toast.LENGTH_SHORT).show();
                return;
            }
        }

        final boolean wasJsEnabled = webView.getSettings().getJavaScriptEnabled();
        if (!wasJsEnabled) {
            webView.getSettings().setJavaScriptEnabled(true);
        }

        String wrapperJs = buildExtractorJs(cachedReadabilityJs);

        webView.evaluateJavascript(wrapperJs, value -> {
            if (!wasJsEnabled) {
                webView.getSettings().setJavaScriptEnabled(false);
            }
            try {
                if (value == null || value.equals("null") || value.length() < 20) {
                    restoreWebViewVisibility(webView);
                    Toast.makeText(webView.getContext(), "Kein Artikeltext gefunden", Toast.LENGTH_SHORT).show();
                    return;
                }

                String jsonStr = new JSONArray("[" + value + "]").getString(0);
                JSONObject obj = new JSONObject(jsonStr);
                String title = obj.optString("title", "");
                String contentHtml = obj.optString("content", "");
                String plainText = obj.optString("text", "");

                if (plainText.trim().length() < 120) {
                    restoreWebViewVisibility(webView);
                    Toast.makeText(webView.getContext(), "Kein Artikeltext gefunden", Toast.LENGTH_SHORT).show();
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

                String finalHtml = buildReaderHtml(Html.escapeHtml(title), host, readTime, contentHtml, currentUrl);

                webView.setReaderMode(true, currentUrl);

                String escapedHtml = JSONObject.quote(finalHtml);
                String replaceJs = "(function() {" +
                        "  document.open();" +
                        "  document.write(" + escapedHtml + ");" +
                        "  document.close();" +
                        "  window.scrollTo(0, 0);" +
                        "})();";

                if (!wasJsEnabled) {
                    webView.getSettings().setJavaScriptEnabled(true);
                }
                webView.evaluateJavascript(replaceJs, v -> {
                    if (!wasJsEnabled) {
                        webView.getSettings().setJavaScriptEnabled(false);
                    }
                    restoreWebViewVisibility(webView);
                });
            } catch (Exception e) {
                restoreWebViewVisibility(webView);
                Toast.makeText(webView.getContext(), "Lesemodus-Fehler: " + e.getMessage(), Toast.LENGTH_SHORT).show();
            }
        });
    }

    private static void restoreWebViewVisibility(NinjaWebView webView) {
        if (webView == null) return;
        webView.setVisibility(View.VISIBLE);
        if (webView.getAlpha() < 1f) {
            webView.animate().alpha(1f).setDuration(140).start();
        }
    }

    private static String buildExtractorJs(String readabilityCode) {
        return readabilityCode + "\n" +
                "(function() {" +
                "  try {" +
                "    function toAbsUrl(u) {" +
                "      if (!u || u.startsWith('data:') || u.startsWith('blob:')) return '';" +
                "      try { return new URL(u.trim(), window.location.href).href; } catch(e) { return u; }" +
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
                "      if (!isMath && rect.width > 0 && rect.height > 0 && rect.width < 64 && rect.height < 64) {" +
                "        im.setAttribute('data-is-icon', '1');" +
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
                "    docClone.querySelectorAll('nav, footer, aside, [role=\"navigation\"], [role=\"banner\"], [id*=\"comment\"], [class*=\"comment\"], section[class*=\"teaser\"], ul[class*=\"teaser\"], [class*=\"teaser-list\"], [class*=\"teaserlist\"], [class*=\"related\"], [class*=\"more-topics\"], [class*=\"mehr-zum-thema\"], [class*=\"further\"], [class*=\"recommend\"], [class*=\"social\"], [class*=\"share\"], [class*=\"byline\"], [class*=\"breadcrumb\"], .reflist, .references, .navbox, .catlinks, .mw-editsection, #toc, .toc').forEach(function(el) { if (!el.closest('article, main, .mw-parser-output')) el.remove(); });" +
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
                "    docClone.querySelectorAll('img').forEach(function(img) {" +
                "      var isMath = img.className && img.className.indexOf('mwe-math') !== -1;" +
                "      if (!isMath) {" +
                "        var w = parseInt(img.getAttribute('width') || '0', 10);" +
                "        var h = parseInt(img.getAttribute('height') || '0', 10);" +
                "        if ((w > 0 && w < 64) || (h > 0 && h < 64)) { img.remove(); return; }" +
                "        var metaStr = ((img.className || '') + ' ' + (img.id || '') + ' ' + (img.getAttribute('alt') || '')).toLowerCase();" +
                "        if (/\\b(icon|logo|avatar|badge|emoji|symbol|mail|envelope|clock)\\b/.test(metaStr)) { img.remove(); return; }" +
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
                "    cleanDiv.querySelectorAll('img').forEach(function(img) {" +
                "      var s = img.getAttribute('src') || '';" +
                "      if (!s || s.startsWith('data:')) { img.remove(); return; }" +
                "      img.setAttribute('referrerpolicy', 'no-referrer');" +
                "      img.setAttribute('onerror', \"if(!this.dataset.retried && this.src.indexOf('?')!==-1){this.dataset.retried='1';this.src=this.src.split('?')[0];}else{this.classList.add('img-broken');}\");" +
                "      if (img.getAttribute('data-inline') === '1') {" +
                "        img.className = 'reader-inline-img';" +
                "      } else {" +
                "        img.className = 'reader-full-img';" +
                "      }" +
                "    });" +
                "    cleanDiv.querySelectorAll('p, ul, ol, div').forEach(function(block) {" +
                "      if (block.querySelector('img, pre, code')) return;" +
                "      var totalText = block.textContent.replace(/\\s+/g, ' ').trim();" +
                "      if (totalText.length === 0) { block.remove(); return; }" +
                "      var linkText = '';" +
                "      block.querySelectorAll('a').forEach(function(a) { linkText += a.textContent.replace(/\\s+/g, ' ').trim(); });" +
                "      if (totalText.length < 320 && (linkText.length / totalText.length) > 0.85) { block.remove(); }" +
                "    });" +
                "    var finalContent = cleanDiv.innerHTML;" +
                "    if (heroImgUrl && finalContent.indexOf('<img') === -1) {" +
                "      finalContent = '<figure><img referrerpolicy=\"no-referrer\" class=\"reader-full-img\" onerror=\"this.classList.add(\\'img-broken\\')\" src=\"' + heroImgUrl + '\"></figure>' + finalContent;" +
                "    }" +
                "    return JSON.stringify({ title: article.title || '', content: finalContent, text: article.textContent || '' });" +
                "  } catch (e) {" +
                "    return JSON.stringify({ title: 'JS-Fehler', content: '<p>' + String(e) + '</p>', text: String(e) + '                                                                                                                        ' });" +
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

    private static String buildReaderHtml(String title, String host, int readTime, String content, String currentUrl) {
        String readTimeSpan = "<span style=\"white-space:nowrap;\">" + readTime + " Min. Lesezeit</span>";
        String metaLine = host.isEmpty()
                ? readTimeSpan
                : "<span>" + host + " &middot;</span> " + readTimeSpan;

        return "<!DOCTYPE html>" +
                "<html>" +
                "<head>" +
                "  <meta charset=\"utf-8\">" +
                "  <base href=\"" + Html.escapeHtml(currentUrl) + "\">" +
                "  <title>" + title + "</title>" +
                "  <meta name=\"viewport\" content=\"width=device-width, initial-scale=1.0\">" +
                "  <meta name=\"color-scheme\" content=\"light dark\">" +
                "  <meta http-equiv=\"Content-Security-Policy\" content=\"default-src 'none'; img-src * data: blob: http: https:; style-src 'unsafe-inline';\">" +
                "  <style>" +
                "    :root {" +
                "      --bg: #F5F2E6; --surface: #DFD8B8; --card: #EAE5D3;" +
                "      --text: #1E1E1A; --muted: #5C5B50; --accent: #436B46;" +
                "      --border: #CFC9AE; --selection: rgba(67, 107, 70, 0.22);" +
                "    }" +
                "    @media (prefers-color-scheme: dark) {" +
                "      :root {" +
                "        --bg: #1A1915; --surface: #2B2920; --card: #23221B;" +
                "        --text: #ECE8DA; --muted: #ABA695; --accent: #8EC092;" +
                "        --border: #3D3B2F; --selection: rgba(142, 192, 146, 0.28);" +
                "      }" +
                "    }" +
                "    * { box-sizing: border-box; }" +
                "    ::selection { background: var(--selection); }" +
                "    body {" +
                "      max-width: 62ch; margin: 0 auto; padding: 20px 18px 72px 18px;" +
                "      font-family: -apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, Helvetica, Arial, sans-serif;" +
                "      font-size: 17.5px; line-height: 1.66; color: var(--text);" +
                "      background-color: var(--bg); word-wrap: break-word;" +
                "      -webkit-font-smoothing: antialiased;" +
                "    }" +
                "    .article-header {" +
                "      padding-bottom: 18px; margin-bottom: 22px;" +
                "      border-bottom: 1.5px solid var(--border);" +
                "    }" +
                "    .meta {" +
                "      display: inline-flex; flex-wrap: wrap; align-items: center; gap: 3px 6px;" +
                "      background-color: var(--surface); padding: 6px 12px;" +
                "      border-radius: 12px; font-size: 0.70em; line-height: 1.35;" +
                "      text-transform: uppercase; letter-spacing: 0.06em;" +
                "      color: var(--accent); font-weight: 700; margin-bottom: 14px;" +
                "      max-width: 100%;" +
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
                "      background: var(--card); border-radius: 16px;" +
                "      border: 1px solid var(--border);" +
                "    }" +
                "    li { margin-bottom: 0.45em; }" +
                "    li:last-child { margin-bottom: 0; }" +
                "    li::marker { color: var(--accent); font-weight: 700; }" +
                "    aside {" +
                "      margin: 1.6em 0; padding: 15px 16px;" +
                "      background: var(--card); border-radius: 16px;" +
                "      border: 1px solid var(--border);" +
                "      border-top: 3.5px solid var(--accent);" +
                "      font-size: 0.95em;" +
                "    }" +
                "    aside > *:first-child { margin-top: 0; }" +
                "    aside > *:last-child { margin-bottom: 0; }" +
                "    figure {" +
                "      margin: 1.6em 0 2.1em 0; padding: 0; background: var(--card);" +
                "      border-radius: 16px; border: 1px solid var(--border);" +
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
                "      border-radius: 16px; border: 1px solid var(--border);" +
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
                "    blockquote {" +
                "      position: relative; margin: 1.6em 0; padding: 14px 18px;" +
                "      background: var(--card); border-left: 4px solid var(--accent);" +
                "      border-radius: 0 16px 16px 0; font-style: italic; color: var(--text);" +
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
                "      border: 1px solid var(--border); border-radius: 14px;" +
                "      overflow-x: auto; line-height: 1.45;" +
                "    }" +
                "    pre code { background: transparent; padding: 0; font-size: 0.84em; }" +
                "    details {" +
                "      margin: 1.4em 0; padding: 12px 15px; background: var(--card);" +
                "      border: 1px solid var(--border); border-radius: 14px;" +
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
                "      background: var(--card); border-radius: 14px; overflow: hidden;" +
                "      display: block; overflow-x: auto;" +
                "    }" +
                "    th { background: var(--surface); color: var(--text); font-weight: 700; }" +
                "    th, td { border: 1px solid var(--border); padding: 9px 11px; text-align: left; }" +
                "  </style>" +
                "</head>" +
                "<body>" +
                "  <div class=\"article-header\">" +
                "    <div class=\"meta\">" + metaLine + "</div>" +
                "    <h1>" + title + "</h1>" +
                "  </div>" +
                content +
                "</body>" +
                "</html>";
    }
}

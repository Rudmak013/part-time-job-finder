package com.jobfinder.parser;

import java.net.URI;
import java.net.URISyntaxException;
import java.util.Locale;
import java.util.Set;

/**
 * Canonical form of a URL, so the same page is not crawled or stored twice:
 * lower-case scheme and host, no fragment, no default port, no trailing slash,
 * and tracking parameters (utm_*, gclid, fbclid) removed.
 * The fragment removal and the http/https host check come from Darshan's A1/lab crawler (UWCrawler).
 */
public final class UrlNormalizer {

    private static final Set<String> TRACKING = Set.of("gclid", "fbclid", "mc_cid", "mc_eid", "ref", "src");

    private UrlNormalizer() {
    }

    public static String normalize(String url) {
        if (url == null || url.isBlank()) {
            return "";
        }
        try {
            URI uri = new URI(url.trim());
            String scheme = uri.getScheme() == null ? "https" : uri.getScheme().toLowerCase(Locale.ROOT);
            String host = uri.getHost() == null ? "" : uri.getHost().toLowerCase(Locale.ROOT);
            int port = uri.getPort();
            if ((scheme.equals("http") && port == 80) || (scheme.equals("https") && port == 443)) {
                port = -1;
            }
            String path = uri.getRawPath() == null ? "" : uri.getRawPath();
            if (path.endsWith("/") && path.length() > 1) {
                path = path.substring(0, path.length() - 1);
            }
            String query = cleanQuery(uri.getRawQuery());
            return scheme + "://" + host + (port > 0 ? ":" + port : "") + path + (query.isEmpty() ? "" : "?" + query);
        } catch (URISyntaxException e) {
            int hash = url.indexOf('#');
            return (hash >= 0 ? url.substring(0, hash) : url).trim();
        }
    }

    private static String cleanQuery(String rawQuery) {
        if (rawQuery == null || rawQuery.isEmpty()) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        for (String pair : rawQuery.split("&")) {
            String name = pair.contains("=") ? pair.substring(0, pair.indexOf('=')) : pair;
            String lower = name.toLowerCase(Locale.ROOT);
            if (lower.startsWith("utm_") || TRACKING.contains(lower)) {
                continue;
            }
            if (sb.length() > 0) {
                sb.append('&');
            }
            sb.append(pair);
        }
        return sb.toString();
    }

    /** True when the URL is http(s) and its host is {@code allowedHost} or a sub-domain of it. */
    public static boolean isInScope(String url, String allowedHost) {
        try {
            URI uri = URI.create(url);
            String scheme = uri.getScheme();
            String host = uri.getHost();
            if (scheme == null || host == null) {
                return false;
            }
            boolean validScheme = scheme.equalsIgnoreCase("http") || scheme.equalsIgnoreCase("https");
            String h = host.toLowerCase(Locale.ROOT);
            String allowed = allowedHost.toLowerCase(Locale.ROOT);
            return validScheme && (h.equals(allowed) || h.endsWith("." + allowed));
        } catch (IllegalArgumentException e) {
            return false;
        }
    }
}

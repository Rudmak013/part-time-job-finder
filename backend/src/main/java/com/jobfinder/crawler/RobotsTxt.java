package com.jobfinder.crawler;

import java.net.URI;
import java.util.ArrayList;
import java.util.List;

import org.jsoup.Jsoup;

/** Minimal robots.txt reader: the Disallow paths that apply to every crawler (User-agent: *). */
public final class RobotsTxt {

    private RobotsTxt() {
    }

    public static List<String> disallowedPaths(String siteUrl) {
        try {
            URI u = URI.create(siteUrl);
            String body = Jsoup.connect(u.getScheme() + "://" + u.getHost() + "/robots.txt").ignoreContentType(true)
                    .timeout(10_000).execute().body();
            return parse(body);
        } catch (Exception e) {
            return List.of();   // no robots.txt (or unreachable): nothing extra is disallowed
        }
    }

    static List<String> parse(String body) {
        List<String> paths = new ArrayList<>();
        boolean applies = false;
        for (String raw : body.split("\\R")) {
            String line = raw.replaceAll("#.*", "").trim();
            if (line.isEmpty()) {
                continue;
            }
            String lower = line.toLowerCase();
            if (lower.startsWith("user-agent:")) {
                applies = line.substring(11).trim().equals("*");
            } else if (applies && lower.startsWith("disallow:")) {
                String p = line.substring(9).trim();
                if (!p.isEmpty()) {
                    paths.add(p);
                }
            }
        }
        return paths;
    }

    public static boolean isAllowed(String url, List<String> disallowed) {
        try {
            URI u = URI.create(url);
            String path = (u.getRawPath() == null || u.getRawPath().isEmpty() ? "/" : u.getRawPath())
                    + (u.getRawQuery() == null ? "" : "?" + u.getRawQuery());
            for (String d : disallowed) {
                String prefix = d.endsWith("*") ? d.substring(0, d.length() - 1) : d;
                if (prefix.contains("*")) {
                    String regex = prefix.replace("?", "\\?").replace(".", "\\.").replace("*", ".*") + ".*";
                    if (path.matches(regex)) {
                        return false;
                    }
                } else if (path.startsWith(prefix)) {
                    return false;
                }
            }
            return true;
        } catch (IllegalArgumentException e) {
            return false;
        }
    }
}

package com.jobfinder.parser;

import java.util.LinkedHashSet;
import java.util.Optional;
import java.util.Set;

import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.select.Elements;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

/**
 * HTML parser: converts a downloaded career page into text and structured job fields.
 *
 * Origin of the text conversion: Darshan Desai, HTMLtoTextConverter.java (remove script,
 * style, noscript and template elements, take the title, body text and link destinations).
 * New for the final project: structured extraction of one job posting, in this order:
 *   1. schema.org JobPosting JSON-LD, which most career sites embed for search engines,
 *   2. Open Graph / meta tags,
 *   3. common HTML elements (h1 for the title, elements whose class or id mentions
 *      "location", "description", "job-type").
 * Missing fields stay null instead of throwing, so a changed page layout is reported as an
 * incomplete record rather than crashing the crawl.
 */
public class HtmlJobParser {

    private static final ObjectMapper JSON = new ObjectMapper();

    /** Plain-text version of a page (Darshan's conversion). */
    public record PageText(String title, String text, Set<String> links) {
    }

    /** Fields of one job found on a page; any field can be null. */
    public record ParsedJob(String title, String company, String location, String jobType, String postedDate,
                            String description, String url) {
        public boolean hasTitle() {
            return title != null && !title.isBlank();
        }
    }

    public PageText toText(String html, String baseUrl) {
        Document document = Jsoup.parse(html == null ? "" : html, baseUrl == null ? "" : baseUrl);
        document.select("script, style, noscript, template").remove();
        String text = document.body() == null ? document.text() : document.body().text();
        Set<String> links = new LinkedHashSet<>();
        for (Element anchor : document.select("a[href]")) {
            String destination = anchor.absUrl("href").trim();
            if (!destination.isEmpty()) {
                links.add(destination);
            }
        }
        return new PageText(document.title(), text, links);
    }

    public ParsedJob parseJob(String html, String url) {
        Document doc = Jsoup.parse(html == null ? "" : html, url == null ? "" : url);
        Optional<ParsedJob> fromJsonLd = fromJsonLd(doc, url);
        if (fromJsonLd.isPresent() && fromJsonLd.get().hasTitle()) {
            return fromJsonLd.get();
        }
        String title = firstNonBlank(meta(doc, "og:title"), text(doc.selectFirst("h1")), doc.title());
        String company = meta(doc, "og:site_name");
        String location = text(doc.selectFirst("[class*=location], [id*=location], [data-test*=location]"));
        String jobType = text(doc.selectFirst("[class*=job-type], [class*=employment], [data-test*=type]"));
        String description = firstNonBlank(
                text(doc.selectFirst("[class*=description], [id*=description], [data-test*=description]")),
                meta(doc, "og:description"), meta(doc, "description"));
        String posted = text(doc.selectFirst("time, [class*=posted], [class*=date]"));
        return new ParsedJob(title, company, location, jobType, posted, description, url);
    }

    private Optional<ParsedJob> fromJsonLd(Document doc, String url) {
        for (Element script : doc.select("script[type=application/ld+json]")) {
            try {
                JsonNode root = JSON.readTree(script.data());
                JsonNode posting = findJobPosting(root);
                if (posting == null) {
                    continue;
                }
                String title = textOf(posting.get("title"));
                String company = textOf(posting.path("hiringOrganization").get("name"));
                String location = locationOf(posting.get("jobLocation"));
                String jobType = posting.has("employmentType") ? joinValues(posting.get("employmentType")) : null;
                String posted = textOf(posting.get("datePosted"));
                String description = posting.has("description")
                        ? Jsoup.parse(posting.get("description").asText()).text() : null;
                return Optional.of(new ParsedJob(title, company, location, jobType, posted, description, url));
            } catch (Exception badJson) {
                // A broken JSON-LD block is skipped; the HTML fallbacks are tried next
            }
        }
        return Optional.empty();
    }

    private JsonNode findJobPosting(JsonNode node) {
        if (node == null) {
            return null;
        }
        if (node.isArray()) {
            for (JsonNode n : node) {
                JsonNode found = findJobPosting(n);
                if (found != null) {
                    return found;
                }
            }
            return null;
        }
        if ("JobPosting".equalsIgnoreCase(node.path("@type").asText())) {
            return node;
        }
        return node.has("@graph") ? findJobPosting(node.get("@graph")) : null;
    }

    private String locationOf(JsonNode jobLocation) {
        if (jobLocation == null) {
            return null;
        }
        JsonNode loc = jobLocation.isArray() && jobLocation.size() > 0 ? jobLocation.get(0) : jobLocation;
        JsonNode address = loc.path("address");
        StringBuilder sb = new StringBuilder();
        for (String key : new String[]{"streetAddress", "addressLocality", "addressRegion", "postalCode"}) {
            String v = textOf(address.get(key));
            if (v != null && !v.isBlank()) {
                if (sb.length() > 0) {
                    sb.append(", ");
                }
                sb.append(v);
            }
        }
        return sb.length() == 0 ? null : sb.toString();
    }

    private static String joinValues(JsonNode node) {
        if (node.isArray()) {
            StringBuilder sb = new StringBuilder();
            for (JsonNode n : node) {
                if (sb.length() > 0) {
                    sb.append(", ");
                }
                sb.append(n.asText().replace('_', ' '));
            }
            return sb.toString();
        }
        return node.asText().replace('_', ' ');
    }

    private static String textOf(JsonNode n) {
        return n == null || n.isNull() ? null : n.asText();
    }

    private static String meta(Document doc, String name) {
        Elements els = doc.select("meta[property=" + name + "], meta[name=" + name + "]");
        return els.isEmpty() ? null : els.first().attr("content");
    }

    private static String text(Element e) {
        return e == null ? null : e.text();
    }

    private static String firstNonBlank(String... values) {
        for (String v : values) {
            if (v != null && !v.isBlank()) {
                return v.trim();
            }
        }
        return null;
    }
}

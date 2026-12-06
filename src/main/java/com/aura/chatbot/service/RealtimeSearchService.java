package com.aura.chatbot.service;

import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.select.Elements;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.net.URLEncoder;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
public class RealtimeSearchService {
    private static final Logger logger = LoggerFactory.getLogger(RealtimeSearchService.class);

    public List<Map<String, String>> searchWeb(String query, int maxResults) {
        List<Map<String, String>> results = new ArrayList<>();
        try {
            String encoded = URLEncoder.encode(query, StandardCharsets.UTF_8);
            String url = "https://lite.duckduckgo.com/lite/?q=" + encoded;
            Document doc = Jsoup.connect(url)
                    .userAgent("Mozilla/5.0 (Macintosh; Intel Mac OS X 10_15_7) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0.0.0 Safari/537.36")
                    .timeout(8000)
                    .get();

            Elements items = doc.select("a.result-link");
            for (Element item : items) {
                if (results.size() >= maxResults) break;
                if (item != null) {
                    String title = item.text().trim();
                    String href = item.attr("href");
                    String snippet = item.closest("tr").nextElementSibling() != null
                            ? item.closest("tr").nextElementSibling().text().trim() : "";
                    if (href.startsWith("//")) href = "https:" + href;
                    int encodedStart = href.indexOf("uddg=");
                    if (encodedStart >= 0) {
                        String encodedUrl = href.substring(encodedStart + 5);
                        int end = encodedUrl.indexOf('&');
                        if (end >= 0) encodedUrl = encodedUrl.substring(0, end);
                        href = URLDecoder.decode(encodedUrl, StandardCharsets.UTF_8);
                    }
                    if (!title.isEmpty()) {
                        results.add(Map.of(
                                "title", title,
                                "url", href,
                                "snippet", snippet
                        ));
                    }
                }
            }
        } catch (Exception e) {
            logger.warn("Real-time web search failed for '{}': {}", query, e.getMessage());
        }
        return results;
    }

    public String formatSearchContext(List<Map<String, String>> results) {
        if (results == null || results.isEmpty()) return "";
        StringBuilder sb = new StringBuilder("REAL-TIME WEB SEARCH RESULTS:\n");
        for (int i = 0; i < results.size(); i++) {
            Map<String, String> r = results.get(i);
            sb.append("[").append(i + 1).append("] ").append(r.get("title")).append("\n")
              .append("URL: ").append(r.get("url")).append("\n")
              .append("Snippet: ").append(r.get("snippet")).append("\n\n");
        }
        return sb.toString();
    }

    public List<Map<String, String>> deepResearch(String topic) {
        List<Map<String, String>> allResults = new ArrayList<>();
        Set<String> seenUrls = new HashSet<>();

        String[] queries = {
                topic,
                topic + " latest news 2026",
                topic + " analysis architecture features"
        };

        for (String q : queries) {
            for (Map<String, String> r : searchWeb(q, 4)) {
                String u = r.get("url");
                if (u != null && seenUrls.add(u)) {
                    String enrichedSnippet = r.get("snippet");
                    String pageText = fetchPageExcerpt(u);
                    if (!pageText.isBlank()) {
                        enrichedSnippet = enrichedSnippet + "\nPage Excerpt: " + pageText;
                    }
                    allResults.add(Map.of(
                            "title", r.get("title"),
                            "url", u,
                            "snippet", enrichedSnippet
                    ));
                    if (allResults.size() >= 8) return allResults;
                }
            }
        }
        return allResults;
    }

    private String fetchPageExcerpt(String url) {
        try {
            Document doc = Jsoup.connect(url)
                    .userAgent("Mozilla/5.0 (Macintosh; Intel Mac OS X 10_15_7) AppleWebKit/537.36")
                    .timeout(4500)
                    .get();
            String text = doc.body() != null ? doc.body().text() : "";
            return text.length() > 900 ? text.substring(0, 900) : text;
        } catch (Exception e) {
            return "";
        }
    }
}

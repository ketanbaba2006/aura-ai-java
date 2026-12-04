package com.aura.chatbot.service;

import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.select.Elements;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Service
public class RealtimeSearchService {
    private static final Logger logger = LoggerFactory.getLogger(RealtimeSearchService.class);

    public List<Map<String, String>> searchWeb(String query, int maxResults) {
        List<Map<String, String>> results = new ArrayList<>();
        try {
            String encoded = URLEncoder.encode(query, StandardCharsets.UTF_8);
            String url = "https://html.duckduckgo.com/html/?q=" + encoded;
            Document doc = Jsoup.connect(url)
                    .userAgent("Mozilla/5.0 (Macintosh; Intel Mac OS X 10_15_7) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0.0.0 Safari/537.36")
                    .timeout(8000)
                    .get();

            Elements items = doc.select(".result");
            for (Element item : items) {
                if (results.size() >= maxResults) break;
                Element titleEl = item.selectFirst(".result__a");
                Element snippetEl = item.selectFirst(".result__snippet");
                if (titleEl != null) {
                    String title = titleEl.text().trim();
                    String href = titleEl.attr("href");
                    String snippet = snippetEl != null ? snippetEl.text().trim() : "";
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
}

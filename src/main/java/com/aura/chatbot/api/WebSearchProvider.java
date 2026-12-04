package com.aura.chatbot.api;

import com.aura.chatbot.utils.TextUtils;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.apache.hc.client5.http.classic.methods.HttpGet;
import org.apache.hc.client5.http.impl.classic.CloseableHttpClient;
import org.apache.hc.client5.http.impl.classic.HttpClients;
import org.apache.hc.core5.http.io.entity.EntityUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

public class WebSearchProvider {
    private static final Logger logger = LoggerFactory.getLogger(WebSearchProvider.class);
    
    private final CloseableHttpClient httpClient;
    private final ObjectMapper objectMapper;
    
    private static final String DUCKDUCKGO_HTML = "https://html.duckduckgo.com/html/?q=";
    private static final String WIKIPEDIA_API = "https://en.wikipedia.org/w/api.php?action=query&list=search&srsearch=";
    private static final String STACKOVERFLOW_API = "https://api.stackexchange.com/2.3/search/advanced?order=desc&sort=relevance&site=stackoverflow&pagesize=3&q=";

    public WebSearchProvider() {
        this.httpClient = HttpClients.createDefault();
        this.objectMapper = new ObjectMapper();
    }

    public String search(String query) {
        try {
            String encodedQuery = URLEncoder.encode(query, StandardCharsets.UTF_8);
            
            // Try Wikipedia first for factual queries
            if (isFactualQuery(query)) {
                String wikiResult = searchWikipedia(encodedQuery);
                if (wikiResult != null && !wikiResult.isEmpty()) {
                    return wikiResult;
                }
            }
            
            // Try Stack Overflow for programming queries
            if (isProgrammingQuery(query)) {
                String soResult = searchStackOverflow(encodedQuery);
                if (soResult != null && !soResult.isEmpty()) {
                    return soResult;
                }
            }
            
            // Fallback to DuckDuckGo
            return searchDuckDuckGo(encodedQuery);
            
        } catch (Exception e) {
            logger.error("Web search error", e);
            return "Search temporarily unavailable. Please try again later.";
        }
    }

    public String searchProgramming(String query) {
        try {
            String encodedQuery = URLEncoder.encode(query, StandardCharsets.UTF_8);
            return searchStackOverflow(encodedQuery);
        } catch (Exception e) {
            logger.error("Programming search error", e);
            return null;
        }
    }

    public String searchCodeExplanation(String code) {
        // Extract key terms from code for search
        String query = TextUtils.extractSearchTerms(code);
        if (!query.isEmpty()) {
            return search("how does " + query + " work programming");
        }
        return null;
    }

    private String searchWikipedia(String encodedQuery) {
        try {
            String url = WIKIPEDIA_API + encodedQuery + "&format=json";
            HttpGet request = new HttpGet(url);
            request.setHeader("User-Agent", "AURA-Chatbot/1.0");
            
            String response = httpClient.execute(request, httpResponse -> 
                EntityUtils.toString(httpResponse.getEntity()));
            
            JsonNode root = objectMapper.readTree(response);
            JsonNode searchResults = root.path("query").path("search");
            
            if (searchResults.isArray() && searchResults.size() > 0) {
                StringBuilder result = new StringBuilder();
                result.append("**Wikipedia Results:**\n\n");
                
                for (int i = 0; i < Math.min(3, searchResults.size()); i++) {
                    JsonNode item = searchResults.get(i);
                    String title = item.path("title").asText();
                    String snippet = item.path("snippet").asText().replaceAll("<[^>]+>", "");
                    result.append("**").append(title).append("**\n");
                    result.append(snippet).append("\n\n");
                }
                return result.toString();
            }
        } catch (Exception e) {
            logger.debug("Wikipedia search failed", e);
        }
        return null;
    }

    private String searchStackOverflow(String encodedQuery) {
        try {
            String url = STACKOVERFLOW_API + encodedQuery;
            HttpGet request = new HttpGet(url);
            request.setHeader("User-Agent", "AURA-Chatbot/1.0");
            
            String response = httpClient.execute(request, httpResponse -> 
                EntityUtils.toString(httpResponse.getEntity()));
            
            JsonNode root = objectMapper.readTree(response);
            JsonNode items = root.path("items");
            
            if (items.isArray() && items.size() > 0) {
                StringBuilder result = new StringBuilder();
                result.append("**Stack Overflow Results:**\n\n");
                
                for (int i = 0; i < Math.min(3, items.size()); i++) {
                    JsonNode item = items.get(i);
                    String title = item.path("title").asText();
                    String link = item.path("link").asText();
                    int score = item.path("score").asInt();
                    int answerCount = item.path("answer_count").asInt();
                    
                    result.append("**").append(title).append("**\n");
                    result.append("Score: ").append(score).append(" | Answers: ").append(answerCount).append("\n");
                    result.append(link).append("\n\n");
                }
                return result.toString();
            }
        } catch (Exception e) {
            logger.debug("Stack Overflow search failed", e);
        }
        return null;
    }

    private String searchDuckDuckGo(String encodedQuery) {
        try {
            String url = DUCKDUCKGO_HTML + encodedQuery;
            HttpGet request = new HttpGet(url);
            request.setHeader("User-Agent", "Mozilla/5.0 (compatible; AURA-Chatbot/1.0)");
            
            String html = httpClient.execute(request, httpResponse -> 
                EntityUtils.toString(httpResponse.getEntity()));
            
            return parseDuckDuckGoResults(html);
        } catch (Exception e) {
            logger.debug("DuckDuckGo search failed", e);
            return "Web search unavailable. Try a more specific query.";
        }
    }

    private String parseDuckDuckGoResults(String html) {
        // Simple HTML parsing for DuckDuckGo results
        List<String> results = new ArrayList<>();
        String resultClass = "result__snippet";
        int index = 0;
        
        while (index < html.length() && results.size() < 3) {
            int start = html.indexOf(resultClass, index);
            if (start == -1) break;
            
            start = html.indexOf('>', start);
            if (start == -1) break;
            start++;
            
            int end = html.indexOf('<', start);
            if (end == -1) break;
            
            String snippet = html.substring(start, end).trim();
            snippet = snippet.replaceAll("&[^;]+;", "");
            
            if (snippet.length() > 50) {
                results.add(snippet);
            }
            index = end;
        }
        
        if (results.isEmpty()) {
            return "No results found. Try rephrasing your search.";
        }
        
        StringBuilder sb = new StringBuilder();
        sb.append("**Web Search Results:**\n\n");
        for (int i = 0; i < results.size(); i++) {
            sb.append(i + 1).append(". ").append(results.get(i)).append("\n\n");
        }
        return sb.toString();
    }

    private boolean isFactualQuery(String query) {
        String lower = query.toLowerCase();
        return lower.startsWith("what is") || lower.startsWith("who is") || 
               lower.startsWith("when ") || lower.startsWith("where ") ||
               lower.contains("definition") || lower.contains("meaning of");
    }

    private boolean isProgrammingQuery(String query) {
        String lower = query.toLowerCase();
        String[] progTerms = {"code", "program", "function", "class", "error", "exception",
            "java", "python", "javascript", "sql", "api", "library", "framework",
            "algorithm", "syntax", "compile", "debug", "github", "git"};
        
        for (String term : progTerms) {
            if (lower.contains(term)) return true;
        }
        return false;
    }

    public void close() {
        try {
            httpClient.close();
        } catch (Exception e) {
            logger.error("Error closing HTTP client", e);
        }
    }
}
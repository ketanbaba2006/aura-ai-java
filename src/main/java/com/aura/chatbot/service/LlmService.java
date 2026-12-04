package com.aura.chatbot.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.*;
import java.util.function.Consumer;

@Service
public class LlmService {
    private static final Logger logger = LoggerFactory.getLogger(LlmService.class);
    private final ObjectMapper mapper = new ObjectMapper();
    private final HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(15))
            .build();

    @Value("${aura.llm.groq-key:}")
    private String envGroqKey;

    @Value("${aura.llm.gemini-key:}")
    private String envGeminiKey;

    @Value("${aura.llm.openrouter-key:}")
    private String envOpenrouterKey;

    @Value("${aura.llm.nvidia-key:}")
    private String envNvidiaKey;

    @Value("${aura.llm.omniroute-key:}")
    private String envOmnirouteKey;

    @Value("${aura.llm.omniroute-url:https://omniroute.auraainet.xyz/v1/chat/completions}")
    private String omnirouteUrl;

    public record ProviderTarget(String name, String url, String apiKey, List<String> models) {}

    public String streamChat(
            List<Map<String, String>> messages,
            String systemPrompt,
            String preferredProvider,
            String preferredModel,
            String customGroqKey,
            String customGeminiKey,
            String customOpenrouterKey,
            String customNvidiaKey,
            String customOmnirouteKey,
            Consumer<String> onToken
    ) {
        String groqKey = (customGroqKey != null && !customGroqKey.isBlank()) ? customGroqKey : envGroqKey;
        String geminiKey = (customGeminiKey != null && !customGeminiKey.isBlank()) ? customGeminiKey : envGeminiKey;
        String openrouterKey = (customOpenrouterKey != null && !customOpenrouterKey.isBlank()) ? customOpenrouterKey : envOpenrouterKey;
        String nvidiaKey = (customNvidiaKey != null && !customNvidiaKey.isBlank()) ? customNvidiaKey : envNvidiaKey;
        String omnirouteKey = (customOmnirouteKey != null && !customOmnirouteKey.isBlank()) ? customOmnirouteKey : envOmnirouteKey;

        List<ProviderTarget> targets = new ArrayList<>();
        if (groqKey != null && !groqKey.isBlank()) {
            targets.add(new ProviderTarget(
                    "groq",
                    "https://api.groq.com/openai/v1/chat/completions",
                    groqKey,
                    List.of("llama-3.3-70b-versatile", "llama-3.1-8b-instant", "qwen/qwen3.8-27b", "gemma2-9b-it")
            ));
        }
        if (nvidiaKey != null && !nvidiaKey.isBlank()) {
            targets.add(new ProviderTarget(
                    "nvidia",
                    "https://integrate.api.nvidia.com/v1/chat/completions",
                    nvidiaKey,
                    List.of("meta/llama-3.1-70b-instruct", "nvidia/llama-3.1-nemotron-70b-instruct", "qwen/qwen2.5-72b-instruct")
            ));
        }
        if (omnirouteKey != null && !omnirouteKey.isBlank()) {
            targets.add(new ProviderTarget(
                    "omniroute",
                    omnirouteUrl,
                    omnirouteKey,
                    List.of("auto", "llama-3.3-70b-versatile", "gpt-4o-mini")
            ));
        }
        if (geminiKey != null && !geminiKey.isBlank()) {
            targets.add(new ProviderTarget(
                    "gemini",
                    "https://generativelanguage.googleapis.com/v1beta/openai/chat/completions",
                    geminiKey,
                    List.of("gemini-2.5-flash", "gemini-2.0-flash", "gemini-1.5-flash")
            ));
        }
        if (openrouterKey != null && !openrouterKey.isBlank()) {
            targets.add(new ProviderTarget(
                    "openrouter",
                    "https://openrouter.ai/api/v1/chat/completions",
                    openrouterKey,
                    List.of("meta-llama/llama-3.3-70b-instruct:free", "google/gemini-2.0-flash-exp:free", "mistralai/mistral-7b-instruct:free")
            ));
        }

        // Prioritize preferredProvider if specified
        if (preferredProvider != null && !preferredProvider.isBlank() && !"auto".equalsIgnoreCase(preferredProvider)) {
            targets.sort((a, b) -> {
                boolean aMatch = a.name().equalsIgnoreCase(preferredProvider);
                boolean bMatch = b.name().equalsIgnoreCase(preferredProvider);
                return Boolean.compare(bMatch, aMatch);
            });
        }

        List<Map<String, String>> fullMessages = new ArrayList<>();
        if (systemPrompt != null && !systemPrompt.isBlank()) {
            fullMessages.add(Map.of("role", "system", "content", systemPrompt));
        }
        fullMessages.addAll(messages);

        for (ProviderTarget target : targets) {
            List<String> modelPool = new ArrayList<>();
            if (preferredModel != null && !preferredModel.isBlank() && !"auto".equalsIgnoreCase(preferredModel)
                    && (preferredProvider == null || "auto".equalsIgnoreCase(preferredProvider) || target.name().equalsIgnoreCase(preferredProvider))) {
                modelPool.add(preferredModel);
            }
            for (String m : target.models()) {
                if (!modelPool.contains(m)) modelPool.add(m);
            }

            for (String model : modelPool) {
                try {
                    StringBuilder collected = new StringBuilder();
                    boolean ok = callStreamingEndpoint(target, model, fullMessages, chunk -> {
                        collected.append(chunk);
                        onToken.accept(chunk);
                    });
                    if (ok && !collected.isEmpty()) {
                        return collected.toString();
                    }
                } catch (Exception e) {
                    logger.warn("Provider {} model {} failed: {}", target.name(), model, e.getMessage());
                }
            }
        }

        return null;
    }

    public List<Map<String, String>> syncAvailableModels(
            String customGroqKey,
            String customGeminiKey,
            String customOpenrouterKey,
            String customNvidiaKey,
            String customOmnirouteKey
    ) {
        List<Map<String, String>> synced = new ArrayList<>();
        synced.add(Map.of("id", "auto", "provider", "auto", "name", "AURA Auto (Fastest)"));

        String groqKey = (customGroqKey != null && !customGroqKey.isBlank()) ? customGroqKey : envGroqKey;
        String geminiKey = (customGeminiKey != null && !customGeminiKey.isBlank()) ? customGeminiKey : envGeminiKey;
        String openrouterKey = (customOpenrouterKey != null && !customOpenrouterKey.isBlank()) ? customOpenrouterKey : envOpenrouterKey;
        String nvidiaKey = (customNvidiaKey != null && !customNvidiaKey.isBlank()) ? customNvidiaKey : envNvidiaKey;
        String omnirouteKey = (customOmnirouteKey != null && !customOmnirouteKey.isBlank()) ? customOmnirouteKey : envOmnirouteKey;

        if (groqKey != null && !groqKey.isBlank()) {
            synced.addAll(fetchProviderModels("groq", "https://api.groq.com/openai/v1/models", groqKey, false));
        }
        if (nvidiaKey != null && !nvidiaKey.isBlank()) {
            synced.addAll(fetchProviderModels("nvidia", "https://integrate.api.nvidia.com/v1/models", nvidiaKey, false));
        }
        if (omnirouteKey != null && !omnirouteKey.isBlank()) {
            String modelsUrl = omnirouteUrl.replace("/chat/completions", "/models");
            synced.addAll(fetchProviderModels("omniroute", modelsUrl, omnirouteKey, false));
        }
        if (geminiKey != null && !geminiKey.isBlank()) {
            synced.addAll(fetchProviderModels("gemini", "https://generativelanguage.googleapis.com/v1beta/openai/models", geminiKey, false));
        }
        if (openrouterKey != null && !openrouterKey.isBlank()) {
            synced.addAll(fetchProviderModels("openrouter", "https://openrouter.ai/api/v1/models", openrouterKey, true));
        }

        return synced;
    }

    private List<Map<String, String>> fetchProviderModels(String provider, String url, String apiKey, boolean freeOnly) {
        List<Map<String, String>> list = new ArrayList<>();
        try {
            HttpRequest req = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .timeout(Duration.ofSeconds(10))
                    .header("Authorization", "Bearer " + apiKey)
                    .GET()
                    .build();
            HttpResponse<String> resp = httpClient.send(req, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            if (resp.statusCode() >= 200 && resp.statusCode() < 300) {
                JsonNode data = mapper.readTree(resp.body()).path("data");
                if (data.isArray()) {
                    for (JsonNode item : data) {
                        String id = item.path("id").asText("");
                        if (id.isBlank()) continue;
                        if (freeOnly && !id.endsWith(":free")) continue;
                        String label = id + " (" + provider.toUpperCase() + ")";
                        list.add(Map.of("id", id, "provider", provider, "name", label));
                        if (list.size() >= 30) break;
                    }
                }
            }
        } catch (Exception e) {
            logger.warn("Failed to sync models for {}: {}", provider, e.getMessage());
        }
        return list;
    }

    private boolean callStreamingEndpoint(
            ProviderTarget target,
            String model,
            List<Map<String, String>> messages,
            Consumer<String> onToken
    ) throws Exception {
        Map<String, Object> bodyMap = new HashMap<>();
        bodyMap.put("model", model);
        bodyMap.put("messages", messages);
        bodyMap.put("stream", true);
        bodyMap.put("temperature", 0.7);

        String jsonBody = mapper.writeValueAsString(bodyMap);

        HttpRequest.Builder reqBuilder = HttpRequest.newBuilder()
                .uri(URI.create(target.url()))
                .timeout(Duration.ofSeconds(60))
                .header("Content-Type", "application/json")
                .header("Authorization", "Bearer " + target.apiKey())
                .POST(HttpRequest.BodyPublishers.ofString(jsonBody, StandardCharsets.UTF_8));

        if ("openrouter".equalsIgnoreCase(target.name())) {
            reqBuilder.header("HTTP-Referer", "https://auraainet.xyz");
            reqBuilder.header("X-Title", "AURA AI");
        }

        HttpResponse<java.io.InputStream> response = httpClient.send(
                reqBuilder.build(),
                HttpResponse.BodyHandlers.ofInputStream()
        );

        if (response.statusCode() < 200 || response.statusCode() >= 300) {
            logger.warn("HTTP {} from {} ({})", response.statusCode(), target.name(), model);
            return false;
        }

        try (BufferedReader reader = new BufferedReader(new InputStreamReader(response.body(), StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                if (!line.startsWith("data:")) continue;
                String data = line.substring(5).trim();
                if (data.isEmpty() || "[DONE]".equals(data)) continue;

                try {
                    JsonNode root = mapper.readTree(data);
                    JsonNode choices = root.path("choices");
                    if (choices.isArray() && !choices.isEmpty()) {
                        JsonNode delta = choices.get(0).path("delta");
                        if (delta.has("content") && !delta.get("content").isNull()) {
                            String content = delta.get("content").asText();
                            if (!content.isEmpty()) {
                                onToken.accept(content);
                            }
                        }
                    }
                } catch (Exception ignored) {
                    // Ignore malformed SSE keepalive chunks
                }
            }
        }
        return true;
    }
}

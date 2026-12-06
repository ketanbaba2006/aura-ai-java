package com.aura.chatbot.controller;

import com.aura.chatbot.service.ConversationService;
import com.aura.chatbot.service.DocumentGeneratorService;
import com.aura.chatbot.service.DocumentService;
import com.aura.chatbot.service.InputUnderstandingService;
import com.aura.chatbot.service.LlmService;
import com.aura.chatbot.service.RealtimeSearchService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.util.*;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

@RestController
@CrossOrigin(origins = "*")
public class ChatController {
    private static final Logger logger = LoggerFactory.getLogger(ChatController.class);

    private final LlmService llmService;
    private final RealtimeSearchService searchService;
    private final DocumentService documentService;
    private final DocumentGeneratorService documentGeneratorService;
    private final ConversationService conversationService;
    private final InputUnderstandingService inputUnderstandingService;
    private final ObjectMapper mapper = new ObjectMapper();
    private final ExecutorService executor = Executors.newCachedThreadPool();

    private static final String SYSTEM_PROMPT = """
            You are AURA AI (Autonomous Universal Reasoning Agent), a super-intelligent, polished conversational AI assistant created and developed by Ketan Lade.
            - Provide clear, accurate, well-structured Markdown responses (headings, bullet points, tables, and syntax-highlighted code blocks when appropriate).
            - When real-time web search results are provided, incorporate them accurately and cite sources with [1], [2], etc.
            - When uploaded document contents are provided, analyze them thoroughly and answer strictly based on the user's command.
            - Be direct, helpful, and natural like ChatGPT.
            """;

    public ChatController(LlmService llmService,
                          RealtimeSearchService searchService,
                          DocumentService documentService,
                          DocumentGeneratorService documentGeneratorService,
                          ConversationService conversationService,
                          InputUnderstandingService inputUnderstandingService) {
        this.llmService = llmService;
        this.searchService = searchService;
        this.documentService = documentService;
        this.documentGeneratorService = documentGeneratorService;
        this.conversationService = conversationService;
        this.inputUnderstandingService = inputUnderstandingService;
    }

    @GetMapping({"/api/v1/health", "/api/health", "/health"})
    public Map<String, Object> health() {
        return Map.of(
                "status", "healthy",
                "engine", "AURA AI Java 2.0",
                "version", "2.0.0",
                "maxUploadMb", 20
        );
    }

    @GetMapping({"/api/models", "/api/v1/models"})
    public Map<String, Object> listModels() {
        List<Map<String, String>> models = List.of(
                Map.of("id", "auto", "provider", "auto", "name", "AURA Auto (Fastest Failover)", "description", "Automatically selects the fastest available model"),
                Map.of("id", "llama-3.3-70b-versatile", "provider", "groq", "name", "Llama 3.3 70B (Groq)", "description", "High-intelligence reasoning & coding"),
                Map.of("id", "llama-3.1-8b-instant", "provider", "groq", "name", "Llama 3.1 8B Instant (Groq)", "description", "Ultra-fast responses"),
                Map.of("id", "qwen/qwen3.8-27b", "provider", "groq", "name", "Qwen 3.8 27B (Groq)", "description", "Strong multilingual & analytical model"),
                Map.of("id", "gemini-2.5-flash", "provider", "gemini", "name", "Gemini 2.5 Flash", "description", "Google's fast multimodal reasoning model"),
                Map.of("id", "meta/llama-3.1-70b-instruct", "provider", "nvidia", "name", "Llama 3.1 70B (NVIDIA NIM)", "description", "NVIDIA NIM accelerated inference"),
                Map.of("id", "nvidia/llama-3.1-nemotron-70b-instruct", "provider", "nvidia", "name", "Nemotron 70B (NVIDIA NIM)", "description", "NVIDIA Nemotron reasoning model"),
                Map.of("id", "auto", "provider", "omniroute", "name", "OmniRoute Auto", "description", "Unified OmniRoute AI gateway"),
                Map.of("id", "meta-llama/llama-3.3-70b-instruct:free", "provider", "openrouter", "name", "Llama 3.3 70B (OpenRouter Free)", "description", "Free-tier open-weights model")
        );
        return Map.of("models", models);
    }

    @PostMapping({"/api/models/sync", "/api/v1/models/sync"})
    public Map<String, Object> syncModels(@RequestBody(required = false) Map<String, String> body) {
        String groqKey = body != null ? body.get("custom_groq_key") : null;
        String geminiKey = body != null ? body.get("custom_gemini_key") : null;
        String openrouterKey = body != null ? body.get("custom_openrouter_key") : null;
        String nvidiaKey = body != null ? body.get("custom_nvidia_key") : null;
        String omnirouteKey = body != null ? body.get("custom_omniroute_key") : null;

        List<Map<String, String>> synced = llmService.syncAvailableModels(
                groqKey, geminiKey, openrouterKey, nvidiaKey, omnirouteKey
        );
        return Map.of("models", synced, "count", synced.size());
    }

    @GetMapping({"/api/chat/conversations", "/api/v1/chat/conversations"})
    public List<ConversationService.Conversation> listConversations() {
        return conversationService.listAll();
    }

    @PostMapping({"/api/chat/conversations", "/api/v1/chat/conversations"})
    public ConversationService.Conversation createConversation(@RequestBody(required = false) Map<String, String> body) {
        String title = body != null ? body.getOrDefault("title", "New Chat") : "New Chat";
        return conversationService.create(title);
    }

    @GetMapping({"/api/chat/conversations/{id}/messages", "/api/v1/chat/conversations/{id}/messages"})
    public List<ConversationService.ChatMsg> getMessages(@PathVariable String id) {
        ConversationService.Conversation c = conversationService.get(id);
        return c != null ? c.messages : List.of();
    }

    @PatchMapping({"/api/chat/conversations/{id}", "/api/v1/chat/conversations/{id}"})
    public Map<String, Object> updateConversation(@PathVariable String id, @RequestBody Map<String, Object> body) {
        if (body.containsKey("title")) {
            conversationService.rename(id, String.valueOf(body.get("title")));
        }
        if (Boolean.TRUE.equals(body.get("togglePin"))) {
            conversationService.togglePin(id);
        }
        return Map.of("success", true);
    }

    @DeleteMapping({"/api/chat/conversations/{id}", "/api/v1/chat/conversations/{id}"})
    public Map<String, Object> deleteConversation(@PathVariable String id) {
        conversationService.delete(id);
        return Map.of("success", true);
    }

    @PostMapping(value = {"/api/chat", "/api/v1/chat"}, produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter chat(@RequestBody Map<String, Object> body) {
        SseEmitter emitter = new SseEmitter(180_000L);

        executor.submit(() -> {
            try {
                String message = String.valueOf(body.getOrDefault("message", "")).trim();
                String conversationId = body.get("conversationId") != null
                        ? String.valueOf(body.get("conversationId"))
                        : UUID.randomUUID().toString();
                String provider = body.get("provider") != null ? String.valueOf(body.get("provider")) : "auto";
                String model = body.get("model") != null ? String.valueOf(body.get("model")) : "auto";
                String customGroqKey = body.get("custom_groq_key") != null ? String.valueOf(body.get("custom_groq_key")) : null;
                String customGeminiKey = body.get("custom_gemini_key") != null ? String.valueOf(body.get("custom_gemini_key")) : null;
                String customOpenrouterKey = body.get("custom_openrouter_key") != null ? String.valueOf(body.get("custom_openrouter_key")) : null;
                String customNvidiaKey = body.get("custom_nvidia_key") != null ? String.valueOf(body.get("custom_nvidia_key")) : null;
                String customOmnirouteKey = body.get("custom_omniroute_key") != null ? String.valueOf(body.get("custom_omniroute_key")) : null;

                @SuppressWarnings("unchecked")
                List<Map<String, Object>> attachments = body.get("attachments") instanceof List<?> list
                        ? (List<Map<String, Object>>) list
                        : List.of();

                sendEvent(emitter, "conversation_id", Map.of("conversation_id", conversationId));
                conversationService.addMessage(conversationId, "user", message);
                ConversationService.Conversation conv = conversationService.get(conversationId);

                // 1. Build document context if files are attached (or remembered from earlier in this conversation)
                StringBuilder docContext = new StringBuilder();
                Set<String> docIdsToInclude = new LinkedHashSet<>();
                if (conv != null) {
                    docIdsToInclude.addAll(conv.attachedDocumentIds);
                }
                for (Map<String, Object> att : attachments) {
                    String fileId = String.valueOf(att.getOrDefault("uploadFileId", att.getOrDefault("fileId", "")));
                    if (!fileId.isBlank()) {
                        docIdsToInclude.add(fileId);
                        if (conv != null && !conv.attachedDocumentIds.contains(fileId)) {
                            conv.attachedDocumentIds.add(fileId);
                        }
                    }
                }
                if (!docIdsToInclude.isEmpty()) {
                    sendEvent(emitter, "status", Map.of("content", "Analyzing uploaded document(s)..."));
                    for (String fileId : docIdsToInclude) {
                        DocumentService.StoredDocument doc = documentService.getDocument(fileId);
                        if (doc != null) {
                            docContext.append("\n=== UPLOADED DOCUMENT: ").append(doc.name).append(" ===\n")
                                      .append(doc.extractedText).append("\n=== END DOCUMENT ===\n");
                        }
                    }
                }

                // 2. Real-time web search or Deep Research (skip if user is asking about an attached document)
                String searchContext = "";
                boolean isAskingAboutAttachment = !attachments.isEmpty()
                        || (!docIdsToInclude.isEmpty() && (message.toLowerCase().contains("this") || message.toLowerCase().contains("document") || message.toLowerCase().contains("file") || message.toLowerCase().contains("pdf")));

                boolean isDeepResearch = !isAskingAboutAttachment && (Boolean.TRUE.equals(body.get("deepResearch"))
                        || message.toLowerCase().contains("[deep research]")
                        || message.toLowerCase().contains("deep research")
                        || message.toLowerCase().contains("deepresearch"));

                if (isDeepResearch) {
                    sendEvent(emitter, "status", Map.of("content", "Conducting Deep Research across multiple live sources..."));
                    String cleanQuery = message.replaceAll("(?i)\\[deep research\\]|deep\\s*research|now do a|on", "").trim();
                    if (cleanQuery.isBlank()) cleanQuery = message;
                    List<Map<String, String>> results = searchService.deepResearch(cleanQuery);
                    if (!results.isEmpty()) {
                        searchContext = searchService.formatSearchContext(results)
                                + "\nDEEP RESEARCH INSTRUCTIONS: Synthesize a comprehensive, publication-grade report with Executive Summary, Key Findings, Detailed Analysis, Comparison Table (if applicable), and inline citations [1], [2].\n";
                        sendEvent(emitter, "sources", Map.of("sources", results));
                    }
                } else if (!isAskingAboutAttachment && shouldSearchWeb(message)) {
                    sendEvent(emitter, "status", Map.of("content", "Searching real-time web sources..."));
                    String cleanQuery = message.replace("[Search web]", "").trim();
                    List<Map<String, String>> results = searchService.searchWeb(cleanQuery, 6);
                    if (!results.isEmpty()) {
                        searchContext = searchService.formatSearchContext(results);
                        sendEvent(emitter, "sources", Map.of("sources", results));
                    }
                }

                String requestedFormat = detectRequestedFormat(message);

                // If user is asking to export the previous response (only when no new file is attached and it's not a question)
                if (requestedFormat != null && attachments.isEmpty() && isPureExportRequest(message) && conv != null) {
                    String lastAssistantContent = findLastAssistantMessage(conv);
                    if (lastAssistantContent != null && !lastAssistantContent.isBlank()) {
                        String docTitle = extractDocumentTitle(lastAssistantContent, conv);
                        DocumentGeneratorService.GeneratedFile gen = documentGeneratorService.generate(docTitle, lastAssistantContent, requestedFormat);
                        String confirmMsg = "Here is your **" + requestedFormat.toUpperCase() + "** document generated from the previous response:";
                        sendEvent(emitter, "token", Map.of("content", confirmMsg));
                        sendEvent(emitter, "document", Map.of(
                                "downloadUrl", "/api/download/" + gen.id(),
                                "filename", gen.filename(),
                                "format", requestedFormat.toUpperCase()
                        ));
                        conversationService.addMessage(conversationId, "assistant", confirmMsg);
                        sendEvent(emitter, "done", Map.of("model", model, "provider", provider));
                        emitter.complete();
                        return;
                    }
                }

                // 3. Build conversation history for LLM
                List<Map<String, String>> history = new ArrayList<>();
                if (conv != null) {
                    int start = Math.max(0, conv.messages.size() - 12);
                    for (int i = start; i < conv.messages.size() - 1; i++) {
                        ConversationService.ChatMsg m = conv.messages.get(i);
                        history.add(Map.of("role", m.role, "content", m.content));
                    }
                }

                StringBuilder finalUserPrompt = new StringBuilder();
                if (!docContext.isEmpty()) {
                    finalUserPrompt.append(docContext).append("\n");
                }
                if (!searchContext.isEmpty()) {
                    finalUserPrompt.append(searchContext).append("\n");
                }
                finalUserPrompt.append("User Request: ").append(message);
                history.add(Map.of("role", "user", "content", finalUserPrompt.toString()));

                InputUnderstandingService.InputAnalysis analysis = inputUnderstandingService.analyze(
                        message, !docIdsToInclude.isEmpty(), isDeepResearch, !searchContext.isBlank()
                );

                sendEvent(emitter, "status", Map.of("content", "Generating response (" + analysis.intent().name().replace("_", " ") + ")..."));

                String reply = llmService.streamChat(
                        history,
                        SYSTEM_PROMPT + "\n" + analysis.systemGuidance(),
                        provider,
                        model,
                        customGroqKey,
                        customGeminiKey,
                        customOpenrouterKey,
                        customNvidiaKey,
                        customOmnirouteKey,
                        token -> sendEvent(emitter, "token", Map.of("content", token))
                );

                boolean hasRealReply = reply != null && !reply.isBlank();
                if (!hasRealReply) {
                    String fallback = !searchContext.isBlank()
                            ? "## Real-Time Findings\n\nAll configured LLM providers were temporarily rate-limited, but here are the live web results:\n\n" + searchContext
                            : "I'm ready to help! Please configure a free Groq, Gemini, NVIDIA, OmniRoute, or OpenRouter API key in **Settings** (or server environment variables) to enable live AI responses.";
                    sendEvent(emitter, "token", Map.of("content", fallback));
                    reply = fallback;
                }

                conversationService.addMessage(conversationId, "assistant", inputUnderstandingService.verifyResponse(reply));

                if (requestedFormat != null && hasRealReply) {
                    try {
                        String docTitle = extractDocumentTitle(reply, conv);
                        DocumentGeneratorService.GeneratedFile gen = documentGeneratorService.generate(docTitle, reply, requestedFormat);
                        sendEvent(emitter, "document", Map.of(
                                "downloadUrl", "/api/download/" + gen.id(),
                                "filename", gen.filename(),
                                "format", requestedFormat.toUpperCase()
                        ));
                    } catch (Exception genEx) {
                        logger.warn("Document generation failed: {}", genEx.getMessage());
                    }
                }

                sendEvent(emitter, "done", Map.of("model", model, "provider", provider));
                emitter.complete();
            } catch (Exception e) {
                logger.error("Chat streaming error", e);
                sendEvent(emitter, "error", Map.of("message", e.getMessage() != null ? e.getMessage() : "Stream error"));
                emitter.completeWithError(e);
            }
        });

        return emitter;
    }

    private boolean isPureExportRequest(String msg) {
        String lower = msg.toLowerCase().trim();
        if (lower.endsWith("?") || lower.startsWith("what") || lower.startsWith("who")
                || lower.startsWith("explain") || lower.startsWith("summarize") || lower.startsWith("read")) {
            return false;
        }
        return msg.split("\\s+").length <= 12
                && (lower.contains("give me") || lower.contains("send me")
                    || lower.contains("in pdf") || lower.contains("as pdf")
                    || lower.contains("pdf format") || lower.contains("docx format")
                    || lower.startsWith("export") || lower.startsWith("convert") || lower.startsWith("download"));
    }

    private String findLastAssistantMessage(ConversationService.Conversation conv) {
        for (int i = conv.messages.size() - 1; i >= 0; i--) {
            ConversationService.ChatMsg m = conv.messages.get(i);
            if ("assistant".equals(m.role) && m.content != null && !m.content.isBlank()
                    && !m.content.startsWith("Here is your **")) {
                return m.content;
            }
        }
        return null;
    }

    private String extractDocumentTitle(String content, ConversationService.Conversation conv) {
        if (content != null && !content.isBlank()) {
            String[] lines = content.replace("\r", "").split("\n");
            for (String raw : lines) {
                String t = raw.trim();
                if (t.isEmpty()) continue;
                if (t.startsWith("# ")) return trimTitle(t.substring(2).trim());
                if (t.startsWith("## ")) return trimTitle(t.substring(3).trim());
                if (t.toLowerCase().startsWith("title:")) return trimTitle(t.substring(6).trim());
                if (t.toLowerCase().startsWith("research paper:")) return trimTitle(t);
                break;
            }
        }
        return findLastUserTitle(conv);
    }

    private String trimTitle(String t) {
        String cleaned = t.replace("**", "").replace("__", "").replace("`", "").trim();
        return cleaned.length() > 80 ? cleaned.substring(0, 80).trim() : cleaned;
    }

    private String findLastUserTitle(ConversationService.Conversation conv) {
        for (int i = conv.messages.size() - 2; i >= 0; i--) {
            ConversationService.ChatMsg m = conv.messages.get(i);
            if ("user".equals(m.role) && m.content != null && !m.content.isBlank()) {
                String t = m.content.replaceAll("^\\[[^\\]]+\\]\\s*", "").trim();
                if (t.isEmpty()) t = m.content.trim();
                return t.length() > 50 ? t.substring(0, 50) : t;
            }
        }
        return "AURA_Document";
    }

    private String detectRequestedFormat(String msg) {
        String lower = msg.toLowerCase();
        if (lower.contains("pdf")) return "pdf";
        if (lower.contains("docx") || lower.contains("word document") || lower.contains("word format")) return "docx";
        if (lower.contains("xlsx") || lower.contains("excel")) return "xlsx";
        if (lower.contains("csv")) return "csv";
        if (lower.contains("markdown") || lower.contains(".md")) return "md";
        if (lower.contains("txt") || lower.contains("text file")) return "txt";
        return null;
    }

    private boolean shouldSearchWeb(String msg) {
        String lower = msg.toLowerCase();
        return lower.contains("[search web]")
                || lower.contains("[deep research]")
                || lower.startsWith("search ")
                || lower.contains("latest ")
                || lower.contains("today")
                || lower.contains("current ")
                || lower.contains("news ")
                || lower.contains("weather ")
                || lower.contains("price of ");
    }

    private void sendEvent(SseEmitter emitter, String eventName, Object data) {
        try {
            emitter.send(SseEmitter.event()
                    .name(eventName)
                    .data(mapper.writeValueAsString(data), MediaType.APPLICATION_JSON));
        } catch (Exception e) {
            logger.debug("Failed to send SSE event {}: {}", eventName, e.getMessage());
        }
    }
}

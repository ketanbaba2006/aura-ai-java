package com.aura.chatbot.service;

import org.springframework.stereotype.Service;

@Service
public class InputUnderstandingService {

    public enum Intent {
        DOCUMENT_ANALYSIS,
        DEEP_RESEARCH,
        REALTIME_SEARCH,
        DOCUMENT_EXPORT,
        COMPARISON_TABLE,
        CODING,
        GENERAL_CHAT
    }

    public record InputAnalysis(
            Intent intent,
            boolean wantsTable,
            boolean wantsPoints,
            boolean wantsCode,
            String systemGuidance
    ) {}

    public InputAnalysis analyze(String rawMessage, boolean hasAttachments, boolean isDeepResearch, boolean isWebSearch) {
        String lower = rawMessage != null ? rawMessage.toLowerCase() : "";

        boolean wantsTable = lower.contains("table") || lower.contains("compare") || lower.contains("comparison") || lower.contains("vs");
        boolean wantsPoints = lower.contains("point") || lower.contains("bullet") || lower.contains("list") || lower.contains("steps");
        boolean wantsCode = lower.contains("code") || lower.contains("java") || lower.contains("python") || lower.contains("javascript")
                || lower.contains("function") || lower.contains("api") || lower.contains("script") || lower.contains("sql");

        Intent intent;
        if (hasAttachments) {
            intent = Intent.DOCUMENT_ANALYSIS;
        } else if (isDeepResearch) {
            intent = Intent.DEEP_RESEARCH;
        } else if (isWebSearch) {
            intent = Intent.REALTIME_SEARCH;
        } else if (wantsTable) {
            intent = Intent.COMPARISON_TABLE;
        } else if (wantsCode) {
            intent = Intent.CODING;
        } else {
            intent = Intent.GENERAL_CHAT;
        }

        StringBuilder guidance = new StringBuilder();
        guidance.append("\n[INPUT UNDERSTANDING LAYER — STRICT EXECUTION RULES]\n");
        guidance.append("- Detected Intent: ").append(intent.name()).append("\n");

        if (hasAttachments) {
            guidance.append("- Ground your answer STRICTLY in the uploaded document(s) provided. Do NOT invent facts not present in the document.\n");
        }
        if (isDeepResearch || isWebSearch) {
            guidance.append("- Use the provided real-time web search results as primary evidence and cite sources with [1], [2], etc.\n");
        }
        if (wantsTable) {
            guidance.append("- You MUST include a well-formatted Markdown comparison table.\n");
        }
        if (wantsPoints) {
            guidance.append("- Present key information in clear, concise bullet/numbered points.\n");
        }
        if (wantsCode) {
            guidance.append("- Provide clean, production-ready, syntax-highlighted code blocks with brief explanations.\n");
        }
        guidance.append("- Be accurate, direct, and never hallucinate.\n");

        return new InputAnalysis(intent, wantsTable, wantsPoints, wantsCode, guidance.toString());
    }

    public String verifyResponse(String response) {
        if (response == null) return "";
        String trimmed = response.trim();
        // Ensure unclosed markdown code fences are closed cleanly
        long fenceCount = trimmed.lines().filter(l -> l.trim().startsWith("```")).count();
        if (fenceCount % 2 != 0) {
            trimmed += "\n```";
        }
        return trimmed;
    }
}

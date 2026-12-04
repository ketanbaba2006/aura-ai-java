package com.aura.chatbot.utils;

import java.util.Arrays;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class TextUtils {
    
    private static final List<String> QUESTION_WORDS = Arrays.asList(
        "what", "how", "why", "when", "where", "who", "which", "whom",
        "can", "could", "would", "should", "is", "are", "do", "does",
        "did", "will", "shall", "may", "might", "must", "tell me",
        "show me", "explain", "describe", "define"
    );
    
    private static final Pattern CODE_BLOCK_PATTERN = Pattern.compile("```(?:\\w+)?\\n([\\s\\S]*?)```|`([^`]+)`");
    private static final Pattern PROGRAMMING_TERMS_PATTERN = Pattern.compile(
        "\\b(?:function|class|method|variable|loop|array|list|map|set|" +
        "api|library|framework|syntax|compile|runtime|debug|error|" +
        "exception|algorithm|data structure|database|query|server|client)\\b",
        Pattern.CASE_INSENSITIVE);

    public static String removeQuestionWords(String query) {
        String result = query.toLowerCase().trim();
        
        for (String word : QUESTION_WORDS) {
            result = result.replaceFirst("^" + word + "\\s+", "");
            result = result.replaceFirst("\\s+" + word + "\\s+", " ");
        }
        
        result = result.replaceAll("[?!.]+$", "");
        return result.trim();
    }

    public static String extractCodeBlock(String text) {
        Matcher matcher = CODE_BLOCK_PATTERN.matcher(text);
        if (matcher.find()) {
            return matcher.group(1) != null ? matcher.group(1).trim() : matcher.group(2).trim();
        }
        
        // If no code block, check if the whole text looks like code
        if (looksLikeCode(text)) {
            return text.trim();
        }
        
        return "";
    }

    public static boolean looksLikeCode(String text) {
        String trimmed = text.trim();
        return trimmed.contains("{") || trimmed.contains(";") || 
               trimmed.contains("def ") || trimmed.contains("function") ||
               trimmed.contains("public ") || trimmed.contains("private ") ||
               trimmed.contains("import ") || trimmed.contains("from ") ||
               trimmed.contains("SELECT ") || trimmed.contains("console.log");
    }

    public static boolean containsKeywords(String text, String keyword) {
        String[] parts = keyword.split("\\s+");
        return Arrays.stream(parts).allMatch(text::contains);
    }

    public static String extractSearchTerms(String code) {
        Matcher matcher = PROGRAMMING_TERMS_PATTERN.matcher(code);
        StringBuilder terms = new StringBuilder();
        
        while (matcher.find()) {
            if (terms.length() > 0) terms.append(" ");
            terms.append(matcher.group());
        }
        
        return terms.toString();
    }

    public static String truncate(String text, int maxLength) {
        if (text.length() <= maxLength) return text;
        return text.substring(0, maxLength - 3) + "...";
    }

    public static String capitalizeFirst(String text) {
        if (text == null || text.isEmpty()) return text;
        return text.substring(0, 1).toUpperCase() + text.substring(1);
    }

    public static List<String> splitIntoSentences(String text) {
        return Arrays.asList(text.split("(?<=[.!?])\\s+"));
    }

    public static boolean isEmpty(String text) {
        return text == null || text.trim().isEmpty();
    }
}
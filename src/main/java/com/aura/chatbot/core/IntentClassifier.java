package com.aura.chatbot.core;

import com.aura.chatbot.utils.TextUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Arrays;
import java.util.List;
import java.util.regex.Pattern;

public class IntentClassifier {
    private static final Logger logger = LoggerFactory.getLogger(IntentClassifier.class);
    
    private static final List<String> PROGRAMMING_KEYWORDS = Arrays.asList(
        "code", "program", "function", "method", "class", "variable", "loop", "array",
        "list", "map", "set", "algorithm", "data structure", "api", "library",
        "framework", "syntax", "compile", "runtime", "debug", "error", "exception",
        "java", "python", "javascript", "typescript", "c++", "c#", "go", "rust",
        "sql", "html", "css", "react", "spring", "django", "node", "express"
    );
    
    private static final List<String> WEB_SEARCH_KEYWORDS = Arrays.asList(
        "search", "find", "look up", "latest", "current", "recent", "news",
        "what is", "who is", "when did", "where is", "how to", "tutorial"
    );
    
    private static final List<String> GREETING_KEYWORDS = Arrays.asList(
        "hello", "hi", "hey", "greetings", "good morning", "good afternoon",
        "good evening", "howdy", "hi there"
    );
    
    private static final List<String> HELP_KEYWORDS = Arrays.asList(
        "help", "commands", "what can you do", "features", "usage"
    );
    
    private static final List<String> CODE_EXPLANATION_KEYWORDS = Arrays.asList(
        "explain", "what does this do", "how does this work", "walk through"
    );
    
    private static final List<String> DEBUG_KEYWORDS = Arrays.asList(
        "debug", "error", "exception", "bug", "not working", "fix", "issue",
        "problem", "crash", "fail", "nullpointer", "stack trace"
    );
    
    private static final Pattern CODE_BLOCK_PATTERN = Pattern.compile("```[\\s\\S]*?```|`[^`]+`");

    public Intent classify(String input) {
        String lower = input.toLowerCase().trim();
        
        if (isGreeting(lower)) {
            return Intent.GREETING;
        }
        
        if (isHelpRequest(lower)) {
            return Intent.HELP;
        }
        
        if (isCodeExplanation(lower)) {
            return Intent.CODE_EXPLANATION;
        }
        
        if (isDebugRequest(lower)) {
            return Intent.DEBUG_HELP;
        }
        
        if (hasCodeBlock(input)) {
            return Intent.CODE_EXPLANATION;
        }
        
        if (isProgrammingQuestion(lower)) {
            return Intent.PROGRAMMING;
        }
        
        if (isWebSearchQuery(lower)) {
            return Intent.WEB_SEARCH;
        }
        
        return Intent.GENERAL_KNOWLEDGE;
    }
    
    private boolean isGreeting(String input) {
        return GREETING_KEYWORDS.stream().anyMatch(input::contains);
    }
    
    private boolean isHelpRequest(String input) {
        return HELP_KEYWORDS.stream().anyMatch(input::contains);
    }
    
    private boolean isCodeExplanation(String input) {
        return CODE_EXPLANATION_KEYWORDS.stream().anyMatch(input::contains);
    }
    
    private boolean isDebugRequest(String input) {
        return DEBUG_KEYWORDS.stream().anyMatch(input::contains);
    }
    
    private boolean hasCodeBlock(String input) {
        return CODE_BLOCK_PATTERN.matcher(input).find();
    }
    
    private boolean isProgrammingQuestion(String input) {
        return PROGRAMMING_KEYWORDS.stream().anyMatch(input::contains);
    }
    
    private boolean isWebSearchQuery(String input) {
        return WEB_SEARCH_KEYWORDS.stream().anyMatch(input::contains) ||
               input.startsWith("search for") ||
               input.startsWith("look up") ||
               input.startsWith("find ");
    }
    
    public enum Intent {
        PROGRAMMING,
        WEB_SEARCH,
        GENERAL_KNOWLEDGE,
        GREETING,
        HELP,
        CODE_EXPLANATION,
        DEBUG_HELP
    }
}
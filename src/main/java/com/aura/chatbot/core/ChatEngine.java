package com.aura.chatbot.core;

import com.aura.chatbot.api.WebSearchProvider;
import com.aura.chatbot.knowledge.KnowledgeBase;
import com.aura.chatbot.utils.TextUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class ChatEngine {
    private static final Logger logger = LoggerFactory.getLogger(ChatEngine.class);
    
    private final KnowledgeBase knowledgeBase;
    private final WebSearchProvider webSearchProvider;
    private final IntentClassifier intentClassifier;

    public ChatEngine(KnowledgeBase knowledgeBase, WebSearchProvider webSearchProvider) {
        this.knowledgeBase = knowledgeBase;
        this.webSearchProvider = webSearchProvider;
        this.intentClassifier = new IntentClassifier();
    }

    public Message process(Message userMessage) {
        logger.debug("Processing message: {}", userMessage.getContent());
        
        IntentClassifier.Intent intent = intentClassifier.classify(userMessage.getContent());
        logger.debug("Detected intent: {}", intent);
        
        String response;
        
        switch (intent) {
            case PROGRAMMING -> response = handleProgrammingQuestion(userMessage.getContent());
            case WEB_SEARCH -> response = handleWebSearch(userMessage.getContent());
            case GENERAL_KNOWLEDGE -> response = handleGeneralKnowledge(userMessage.getContent());
            case GREETING -> response = handleGreeting();
            case HELP -> response = handleHelp();
            case CODE_EXPLANATION -> response = handleCodeExplanation(userMessage.getContent());
            case DEBUG_HELP -> response = handleDebugHelp(userMessage.getContent());
            default -> response = handleDefault(userMessage.getContent());
        }
        
        return new Message(MessageType.BOT, response, userMessage.getConversationId());
    }

    private String handleProgrammingQuestion(String query) {
        String kbResponse = knowledgeBase.getProgrammingAnswer(query);
        if (kbResponse != null && !kbResponse.isEmpty()) {
            return kbResponse;
        }
        
        String webResponse = webSearchProvider.searchProgramming(query);
        if (webResponse != null && !webResponse.isEmpty()) {
            return "From web search:\n" + webResponse;
        }
        
        return "I don't have a specific answer for that programming question. " +
               "Could you provide more details or try rephrasing?";
    }

    private String handleWebSearch(String query) {
        String cleanQuery = TextUtils.removeQuestionWords(query);
        String result = webSearchProvider.search(cleanQuery);
        
        if (result != null && !result.isEmpty()) {
            return "Here's what I found:\n" + result;
        }
        
        return "I couldn't find information about that. Try rephrasing your question.";
    }

    private String handleGeneralKnowledge(String query) {
        String kbResponse = knowledgeBase.getGeneralAnswer(query);
        if (kbResponse != null && !kbResponse.isEmpty()) {
            return kbResponse;
        }
        
        String webResponse = webSearchProvider.search(query);
        if (webResponse != null && !webResponse.isEmpty()) {
            return "From web search:\n" + webResponse;
        }
        
        return "I don't have information on that topic. Try asking about programming, " +
               "or I can search the web for you.";
    }

    private String handleGreeting() {
        return "Hello! I'm AURA, your programming assistant. " +
               "I can help with:\n" +
               "• Programming questions (Java, Python, JavaScript, etc.)\n" +
               "• Code explanations and debugging\n" +
               "• Web searches for real-time information\n" +
               "• General knowledge questions\n\n" +
               "What can I help you with today?";
    }

    private String handleHelp() {
        return "AURA Chatbot Commands:\n" +
               "• Ask programming questions: \"How do I sort a list in Java?\"\n" +
               "• Request code explanation: \"Explain this code: [paste code]\"\n" +
               "• Debug help: \"Why is my code throwing NullPointerException?\"\n" +
               "• Web search: \"Search for latest Java 21 features\"\n" +
               "• General questions: \"What is REST API?\"\n" +
               "• Type 'exit', 'quit', or 'bye' to quit\n\n" +
               "I'm here to help with coding and technical questions!";
    }

    private String handleCodeExplanation(String query) {
        String code = TextUtils.extractCodeBlock(query);
        if (code.isEmpty()) {
            return "Please provide code to explain. You can paste it directly or wrap it in ```code blocks```.";
        }
        
        return knowledgeBase.explainCode(code) + "\n\n" + 
               webSearchProvider.searchCodeExplanation(code);
    }

    private String handleDebugHelp(String query) {
        String kbResponse = knowledgeBase.getDebuggingHelp(query);
        if (kbResponse != null && !kbResponse.isEmpty()) {
            return kbResponse;
        }
        
        return "To help debug, I need more details:\n" +
               "1. What error message are you seeing?\n" +
               "2. What language/framework are you using?\n" +
               "3. Can you share the relevant code snippet?\n" +
               "4. What have you tried so far?";
    }

    private String handleDefault(String query) {
        return "I'm not sure how to help with that. " +
               "Try asking a programming question, request a web search, " +
               "or type 'help' for available commands.";
    }
}
package com.aura.chatbot;

import com.aura.chatbot.core.ChatEngine;
import com.aura.chatbot.core.Message;
import com.aura.chatbot.core.MessageType;
import com.aura.chatbot.knowledge.KnowledgeBase;
import com.aura.chatbot.api.WebSearchProvider;
import com.aura.chatbot.utils.ConsoleUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Scanner;

public class AuraChatbot {
    private static final Logger logger = LoggerFactory.getLogger(AuraChatbot.class);
    
    private final ChatEngine chatEngine;
    private final KnowledgeBase knowledgeBase;
    private final WebSearchProvider webSearchProvider;
    private final Scanner scanner;
    private boolean running = true;

    public AuraChatbot() {
        this.knowledgeBase = new KnowledgeBase();
        this.webSearchProvider = new WebSearchProvider();
        this.chatEngine = new ChatEngine(knowledgeBase, webSearchProvider);
        this.scanner = new Scanner(System.in);
    }

    public void start() {
        ConsoleUtils.printBanner();
        ConsoleUtils.printWelcome();
        
        while (running) {
            try {
                System.out.print(ConsoleUtils.CYAN + "You: " + ConsoleUtils.RESET);
                String input = scanner.nextLine().trim();
                
                if (input.isEmpty()) {
                    continue;
                }
                
                if (isExitCommand(input)) {
                    shutdown();
                    break;
                }
                
                Message userMessage = new Message(MessageType.USER, input);
                Message response = chatEngine.process(userMessage);
                
                ConsoleUtils.printBotResponse(response.getContent());
                
            } catch (Exception e) {
                logger.error("Error processing message", e);
                ConsoleUtils.printError("An error occurred: " + e.getMessage());
            }
        }
        
        scanner.close();
    }

    private boolean isExitCommand(String input) {
        String lower = input.toLowerCase();
        return lower.equals("exit") || lower.equals("quit") || lower.equals("bye") || lower.equals("/exit");
    }

    private void shutdown() {
        running = false;
        ConsoleUtils.printGoodbye();
    }

    public static void main(String[] args) {
        AuraChatbot chatbot = new AuraChatbot();
        chatbot.start();
    }
}
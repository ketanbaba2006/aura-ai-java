package com.aura.chatbot;

import com.aura.chatbot.core.ChatEngine;
import com.aura.chatbot.core.Message;
import com.aura.chatbot.core.MessageType;
import com.aura.chatbot.knowledge.KnowledgeBase;
import com.aura.chatbot.api.WebSearchProvider;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class AuraChatbotTest {

    @Test
    void testChatEngineCreation() {
        KnowledgeBase kb = new KnowledgeBase();
        WebSearchProvider ws = new WebSearchProvider();
        ChatEngine engine = new ChatEngine(kb, ws);
        assertNotNull(engine);
    }

    @Test
    void testGreetingIntent() {
        KnowledgeBase kb = new KnowledgeBase();
        WebSearchProvider ws = new WebSearchProvider();
        ChatEngine engine = new ChatEngine(kb, ws);
        
        Message msg = new Message(MessageType.USER, "hello");
        Message response = engine.process(msg);
        
        assertEquals(MessageType.BOT, response.getType());
        assertTrue(response.getContent().contains("AURA"));
    }

    @Test
    void testHelpIntent() {
        KnowledgeBase kb = new KnowledgeBase();
        WebSearchProvider ws = new WebSearchProvider();
        ChatEngine engine = new ChatEngine(kb, ws);
        
        Message msg = new Message(MessageType.USER, "help");
        Message response = engine.process(msg);
        
        assertEquals(MessageType.BOT, response.getType());
        assertTrue(response.getContent().contains("Commands"));
    }

    @Test
    void testProgrammingQuestion() {
        KnowledgeBase kb = new KnowledgeBase();
        WebSearchProvider ws = new WebSearchProvider();
        ChatEngine engine = new ChatEngine(kb, ws);
        
        Message msg = new Message(MessageType.USER, "how to sort list in java");
        Message response = engine.process(msg);
        
        assertEquals(MessageType.BOT, response.getType());
        assertTrue(response.getContent().toLowerCase().contains("sort"));
    }

    @Test
    void testKnowledgeBaseProgrammingAnswers() {
        KnowledgeBase kb = new KnowledgeBase();
        
        String answer = kb.getProgrammingAnswer("java sort list");
        assertNotNull(answer);
        assertTrue(answer.contains("Collections.sort"));
        
        answer = kb.getProgrammingAnswer("python sort list");
        assertNotNull(answer);
        assertTrue(answer.contains("sort()"));
    }

    @Test
    void testKnowledgeBaseGeneralAnswers() {
        KnowledgeBase kb = new KnowledgeBase();
        
        String answer = kb.getGeneralAnswer("what is api");
        assertNotNull(answer);
        assertTrue(answer.toLowerCase().contains("application programming interface"));
    }

    @Test
    void testMessageCreation() {
        Message msg = new Message(MessageType.USER, "test message");
        
        assertEquals(MessageType.USER, msg.getType());
        assertEquals("test message", msg.getContent());
        assertNotNull(msg.getId());
        assertNotNull(msg.getTimestamp());
        assertNotNull(msg.getConversationId());
    }

    @Test
    void testTextUtils() {
        assertEquals("to sort list in java", 
            com.aura.chatbot.utils.TextUtils.removeQuestionWords("how to sort list in java"));
        
        assertTrue(com.aura.chatbot.utils.TextUtils.containsKeywords(
            "how to sort a list in java", "sort list"));
        
        String code = "public class Test { void method() {} }";
        assertEquals(code, com.aura.chatbot.utils.TextUtils.extractCodeBlock(code));
    }
}
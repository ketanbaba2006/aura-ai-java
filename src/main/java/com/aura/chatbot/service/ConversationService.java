package com.aura.chatbot.service;

import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class ConversationService {

    public static class ChatMsg {
        public String id;
        public String role;
        public String content;
        public String timestamp;

        public ChatMsg(String role, String content) {
            this.id = UUID.randomUUID().toString();
            this.role = role;
            this.content = content;
            this.timestamp = Instant.now().toString();
        }
    }

    public static class Conversation {
        public String id;
        public String title;
        public boolean pinned;
        public String createdAt;
        public String updatedAt;
        public final List<ChatMsg> messages = Collections.synchronizedList(new ArrayList<>());
        public final List<String> attachedDocumentIds = Collections.synchronizedList(new ArrayList<>());

        public Conversation(String title) {
            this.id = UUID.randomUUID().toString();
            this.title = title != null && !title.isBlank() ? title : "New Chat";
            this.pinned = false;
            this.createdAt = Instant.now().toString();
            this.updatedAt = this.createdAt;
        }
    }

    private final Map<String, Conversation> store = new ConcurrentHashMap<>();

    public Conversation create(String title) {
        Conversation c = new Conversation(title);
        store.put(c.id, c);
        return c;
    }

    public Conversation getOrCreate(String id, String fallbackTitle) {
        if (id != null && store.containsKey(id)) {
            return store.get(id);
        }
        Conversation c = new Conversation(fallbackTitle);
        if (id != null && !id.isBlank()) {
            c.id = id;
        }
        store.put(c.id, c);
        return c;
    }

    public Conversation get(String id) {
        return store.get(id);
    }

    public List<Conversation> listAll() {
        List<Conversation> list = new ArrayList<>(store.values());
        list.sort((a, b) -> {
            if (a.pinned != b.pinned) return a.pinned ? -1 : 1;
            return b.updatedAt.compareTo(a.updatedAt);
        });
        return list;
    }

    public void addMessage(String conversationId, String role, String content) {
        Conversation c = getOrCreate(conversationId, content.length() > 30 ? content.substring(0, 30) : content);
        c.messages.add(new ChatMsg(role, content));
        c.updatedAt = Instant.now().toString();
    }

    public void rename(String id, String title) {
        Conversation c = store.get(id);
        if (c != null && title != null && !title.isBlank()) {
            c.title = title.trim();
            c.updatedAt = Instant.now().toString();
        }
    }

    public void togglePin(String id) {
        Conversation c = store.get(id);
        if (c != null) {
            c.pinned = !c.pinned;
        }
    }

    public void delete(String id) {
        store.remove(id);
    }
}

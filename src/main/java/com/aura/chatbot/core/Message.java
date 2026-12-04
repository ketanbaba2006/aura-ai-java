package com.aura.chatbot.core;

import java.time.Instant;
import java.util.UUID;

public class Message {
    private final String id;
    private final MessageType type;
    private final String content;
    private final Instant timestamp;
    private final String conversationId;

    public Message(MessageType type, String content) {
        this.id = UUID.randomUUID().toString();
        this.type = type;
        this.content = content;
        this.timestamp = Instant.now();
        this.conversationId = UUID.randomUUID().toString();
    }

    public Message(MessageType type, String content, String conversationId) {
        this.id = UUID.randomUUID().toString();
        this.type = type;
        this.content = content;
        this.timestamp = Instant.now();
        this.conversationId = conversationId;
    }

    public String getId() {
        return id;
    }

    public MessageType getType() {
        return type;
    }

    public String getContent() {
        return content;
    }

    public Instant getTimestamp() {
        return timestamp;
    }

    public String getConversationId() {
        return conversationId;
    }

    @Override
    public String toString() {
        return "Message{" +
                "id='" + id + '\'' +
                ", type=" + type +
                ", content='" + content + '\'' +
                ", timestamp=" + timestamp +
                ", conversationId='" + conversationId + '\'' +
                '}';
    }
}
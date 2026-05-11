package org.group1.projectbackend.service.impl;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.group1.projectbackend.dto.chat.ChatMessage;
import org.group1.projectbackend.service.ChatMemoryService;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

@Service
public class InMemoryChatMemoryService implements ChatMemoryService {

    private static final int MAX_MESSAGES_PER_SESSION = 10;

    private final Map<String, List<ChatMessage>> chatMemory = new ConcurrentHashMap<>();

    @Override
    public String resolveSessionId(String sessionId) {
        if (!StringUtils.hasText(sessionId)) {
            return UUID.randomUUID().toString();
        }

        return sessionId.trim();
    }

    @Override
    public List<ChatMessage> getMessages(String sessionId) {
        List<ChatMessage> messages = chatMemory.get(sessionId);
        if (messages == null) {
            return List.of();
        }

        synchronized (messages) {
            return List.copyOf(messages);
        }
    }

    @Override
    public void saveMessage(String sessionId, ChatMessage message) {
        List<ChatMessage> messages = chatMemory.computeIfAbsent(sessionId, key -> new ArrayList<>());

        synchronized (messages) {
            messages.add(message);

            while (messages.size() > MAX_MESSAGES_PER_SESSION) {
                messages.remove(0);
            }
        }
    }
}

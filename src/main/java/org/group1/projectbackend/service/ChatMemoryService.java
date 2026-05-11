package org.group1.projectbackend.service;

import java.util.List;
import org.group1.projectbackend.dto.chat.ChatMessage;

public interface ChatMemoryService {

    String resolveSessionId(String sessionId);

    List<ChatMessage> getMessages(String sessionId);

    void saveMessage(String sessionId, ChatMessage message);
}

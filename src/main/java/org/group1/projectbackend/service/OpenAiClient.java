package org.group1.projectbackend.service;

import java.util.List;
import org.group1.projectbackend.dto.chat.ChatMessage;

public interface OpenAiClient {

    String generateResponse(String systemPrompt, String userMessage, List<ChatMessage> history);
}

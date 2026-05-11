package org.group1.projectbackend.service.impl;

import java.util.List;
import org.group1.projectbackend.dto.chat.ChatMessage;
import org.group1.projectbackend.dto.chat.ChatRequest;
import org.group1.projectbackend.dto.chat.ChatResponse;
import org.group1.projectbackend.exception.ChatServiceException;
import org.group1.projectbackend.service.ChatService;
import org.group1.projectbackend.service.ChatMemoryService;
import org.group1.projectbackend.service.OpenAiClient;
import org.group1.projectbackend.service.PersonalityPromptService;
import org.springframework.stereotype.Service;

@Service
public class ChatServiceImpl implements ChatService {

    private final PersonalityPromptService personalityPromptService;
    private final ChatMemoryService chatMemoryService;
    private final OpenAiClient openAiClient;

    public ChatServiceImpl(
            PersonalityPromptService personalityPromptService,
            ChatMemoryService chatMemoryService,
            OpenAiClient openAiClient
    ) {
        this.personalityPromptService = personalityPromptService;
        this.chatMemoryService = chatMemoryService;
        this.openAiClient = openAiClient;
    }

    @Override
    public ChatResponse chat(ChatRequest request) {
        String sessionId = chatMemoryService.resolveSessionId(request.sessionId());
        String resolvedPersonality = personalityPromptService.resolvePersonality(request.personality());
        String systemPrompt = personalityPromptService.getSystemPrompt(request.personality());
        List<ChatMessage> history = chatMemoryService.getMessages(sessionId);
        String content = openAiClient.generateResponse(systemPrompt, request.message(), history);

        chatMemoryService.saveMessage(sessionId, new ChatMessage("user", request.message()));
        chatMemoryService.saveMessage(sessionId, new ChatMessage("assistant", content));

        return new ChatResponse(
                content,
                resolvedPersonality,
                sessionId
        );
    }
}

package org.group1.projectbackend.service.impl;

import java.util.List;
import org.group1.projectbackend.config.ChatProperties;
import org.group1.projectbackend.dto.chat.ChatMessage;
import org.group1.projectbackend.dto.chat.ChatRequest;
import org.group1.projectbackend.dto.chat.ChatResponse;
import org.group1.projectbackend.exception.ChatServiceException;
import org.group1.projectbackend.service.ChatService;
import org.group1.projectbackend.service.ChatMemoryService;
import org.group1.projectbackend.service.PersonalityPromptService;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

@Service
public class ChatServiceImpl implements ChatService {

    private final RestClient openAiRestClient;
    private final ChatProperties chatProperties;
    private final PersonalityPromptService personalityPromptService;
    private final ChatMemoryService chatMemoryService;

    public ChatServiceImpl(
            RestClient openAiRestClient,
            ChatProperties chatProperties,
            PersonalityPromptService personalityPromptService,
            ChatMemoryService chatMemoryService
    ) {
        this.openAiRestClient = openAiRestClient;
        this.chatProperties = chatProperties;
        this.personalityPromptService = personalityPromptService;
        this.chatMemoryService = chatMemoryService;
    }

    @Override
    public ChatResponse chat(ChatRequest request) {
        String sessionId = chatMemoryService.resolveSessionId(request.sessionId());
        String resolvedPersonality = personalityPromptService.resolvePersonality(request.personality());
        String systemPrompt = personalityPromptService.getSystemPrompt(request.personality());

        if (!StringUtils.hasText(chatProperties.getApiKey())) {
            throw new ChatServiceException("Chat AI integration is not configured. Set chat.ai.api-key to enable the service.");
        }

        try {
            OpenAiChatResponse response = openAiRestClient.post()
                    .uri("/chat/completions")
                    .contentType(MediaType.APPLICATION_JSON)
                    .header("Authorization", "Bearer " + chatProperties.getApiKey())
                    .body(new OpenAiChatRequest(
                            chatProperties.getModel(),
                            buildMessages(sessionId, systemPrompt, request.message())
                    ))
                    .retrieve()
                    .body(OpenAiChatResponse.class);

            String content = extractResponseContent(response);
            chatMemoryService.saveMessage(sessionId, new ChatMessage("user", request.message()));
            chatMemoryService.saveMessage(sessionId, new ChatMessage("assistant", content));

            return new ChatResponse(
                    content,
                    resolvedPersonality,
                    sessionId
            );
        } catch (RestClientException ex) {
            throw new ChatServiceException("Failed to fetch response from AI service", ex);
        }
    }

    private List<OpenAiMessage> buildMessages(String sessionId, String systemPrompt, String userMessage) {
        List<ChatMessage> history = chatMemoryService.getMessages(sessionId);
        List<OpenAiMessage> messages = new java.util.ArrayList<>();

        messages.add(new OpenAiMessage("system", systemPrompt));

        for (ChatMessage message : history) {
            messages.add(new OpenAiMessage(message.role(), message.content()));
        }

        messages.add(new OpenAiMessage("user", userMessage));
        return messages;
    }

    private String extractResponseContent(OpenAiChatResponse response) {
        if (response == null
                || response.choices() == null
                || response.choices().isEmpty()
                || response.choices().getFirst().message() == null
                || !StringUtils.hasText(response.choices().getFirst().message().content())) {
            throw new ChatServiceException("AI service returned an empty response");
        }

        return response.choices().getFirst().message().content();
    }

    private record OpenAiChatRequest(
            String model,
            List<OpenAiMessage> messages
    ) {
    }

    private record OpenAiMessage(
            String role,
            String content
    ) {
    }

    private record OpenAiChatResponse(
            List<OpenAiChoice> choices
    ) {
    }

    private record OpenAiChoice(
            OpenAiMessage message
    ) {
    }
}

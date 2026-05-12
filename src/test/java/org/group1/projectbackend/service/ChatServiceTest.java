package org.group1.projectbackend.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import org.group1.projectbackend.dto.chat.ChatMessage;
import org.group1.projectbackend.dto.chat.ChatRequest;
import org.group1.projectbackend.dto.chat.ChatResponse;
import org.group1.projectbackend.exception.AiServiceUnavailableException;
import org.group1.projectbackend.service.impl.ChatServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@ExtendWith(MockitoExtension.class)
class ChatServiceTest {

    @Mock
    private PersonalityPromptService personalityPromptService;

    @Mock
    private ChatMemoryService chatMemoryService;

    @Mock
    private OpenAiClient openAiClient;

    @InjectMocks
    private ChatServiceImpl chatService;

    private ChatRequest request;
    private List<ChatMessage> history;

    @BeforeEach
    void setUp() {
        request = new ChatRequest(
                "technical-support",
                "How do I reset a locked account?",
                null
        );

        history = List.of(
                new ChatMessage("user", "Previous question"),
                new ChatMessage("assistant", "Previous answer")
        );
    }

    @Test
    void shouldCoordinateChatFlowAcrossServices() {
        when(chatMemoryService.resolveSessionId(null)).thenReturn("session-123");
        when(personalityPromptService.resolvePersonality("technical-support")).thenReturn("technical-support");
        when(personalityPromptService.getSystemPrompt("technical-support")).thenReturn("You are a technical support assistant.");
        when(chatMemoryService.getMessages("session-123")).thenReturn(history);
        when(openAiClient.generateResponse(
                "You are a technical support assistant.",
                "How do I reset a locked account?",
                history
        )).thenReturn("Reset the account by unlocking the user and issuing a password reset.");

        ChatResponse response = chatService.chat(request);

        assertThat(response.response()).isEqualTo("Reset the account by unlocking the user and issuing a password reset.");
        assertThat(response.personality()).isEqualTo("technical-support");
        assertThat(response.sessionId()).isEqualTo("session-123");

        InOrder inOrder = inOrder(chatMemoryService, personalityPromptService, openAiClient);
        inOrder.verify(chatMemoryService).resolveSessionId(null);
        inOrder.verify(personalityPromptService).resolvePersonality("technical-support");
        inOrder.verify(personalityPromptService).getSystemPrompt("technical-support");
        inOrder.verify(chatMemoryService).getMessages("session-123");
        inOrder.verify(openAiClient).generateResponse(
                "You are a technical support assistant.",
                "How do I reset a locked account?",
                history
        );
        inOrder.verify(chatMemoryService).saveMessage(
                "session-123",
                new ChatMessage("user", "How do I reset a locked account?")
        );
        inOrder.verify(chatMemoryService).saveMessage(
                "session-123",
                new ChatMessage("assistant", "Reset the account by unlocking the user and issuing a password reset.")
        );
    }

    @Test
    void shouldUseGeneratedSessionIdInResponse() {
        when(chatMemoryService.resolveSessionId(any())).thenReturn("generated-session-id");
        when(personalityPromptService.resolvePersonality(any())).thenReturn("agent");
        when(personalityPromptService.getSystemPrompt(any())).thenReturn("You are a professional agent.");
        when(chatMemoryService.getMessages("generated-session-id")).thenReturn(List.of());
        when(openAiClient.generateResponse(any(), eq("How do I reset a locked account?"), eq(List.of())))
                .thenReturn("Here is a helpful answer.");

        ChatResponse response = chatService.chat(request);

        assertThat(response.sessionId()).isEqualTo("generated-session-id");
        verify(chatMemoryService).saveMessage(
                "generated-session-id",
                new ChatMessage("user", "How do I reset a locked account?")
        );
        verify(chatMemoryService).saveMessage(
                "generated-session-id",
                new ChatMessage("assistant", "Here is a helpful answer.")
        );
    }

    @Test
    void shouldPropagateOpenAiClientExceptionWithoutSavingHistory() {
        when(chatMemoryService.resolveSessionId(null)).thenReturn("session-123");
        when(personalityPromptService.resolvePersonality("technical-support")).thenReturn("technical-support");
        when(personalityPromptService.getSystemPrompt("technical-support")).thenReturn("You are a technical support assistant.");
        when(chatMemoryService.getMessages("session-123")).thenReturn(history);
        when(openAiClient.generateResponse(
                "You are a technical support assistant.",
                "How do I reset a locked account?",
                history
        )).thenThrow(new AiServiceUnavailableException(
                "The AI service could not be reached. Please try again later."
        ));

        assertThatThrownBy(() -> chatService.chat(request))
                .isInstanceOf(AiServiceUnavailableException.class)
                .hasMessage("The AI service could not be reached. Please try again later.");

        verify(chatMemoryService, never()).saveMessage(eq("session-123"), any(ChatMessage.class));
    }
}

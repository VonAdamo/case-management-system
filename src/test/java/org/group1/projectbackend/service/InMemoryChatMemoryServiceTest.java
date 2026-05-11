package org.group1.projectbackend.service;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.group1.projectbackend.dto.chat.ChatMessage;
import org.group1.projectbackend.service.impl.InMemoryChatMemoryService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class InMemoryChatMemoryServiceTest {

    private ChatMemoryService chatMemoryService;

    @BeforeEach
    void setUp() {
        chatMemoryService = new InMemoryChatMemoryService();
    }

    @Test
    void shouldCreateNewSessionIdWhenMissing() {
        String sessionId = chatMemoryService.resolveSessionId(null);

        assertThat(sessionId).isNotBlank();
    }

    @Test
    void shouldReuseProvidedSessionId() {
        String sessionId = chatMemoryService.resolveSessionId("session-123");

        assertThat(sessionId).isEqualTo("session-123");
    }

    @Test
    void shouldReturnEmptyHistoryForUnknownSession() {
        List<ChatMessage> messages = chatMemoryService.getMessages("missing-session");

        assertThat(messages).isEmpty();
    }

    @Test
    void shouldStoreUserAndAssistantMessages() {
        String sessionId = "session-123";

        chatMemoryService.saveMessage(sessionId, new ChatMessage("user", "Hello"));
        chatMemoryService.saveMessage(sessionId, new ChatMessage("assistant", "Hi there"));

        List<ChatMessage> messages = chatMemoryService.getMessages(sessionId);

        assertThat(messages).hasSize(2);
        assertThat(messages.get(0).role()).isEqualTo("user");
        assertThat(messages.get(1).role()).isEqualTo("assistant");
    }

    @Test
    void shouldKeepOnlyTenLatestMessagesPerSession() {
        String sessionId = "session-123";

        for (int index = 1; index <= 12; index++) {
            chatMemoryService.saveMessage(sessionId, new ChatMessage("user", "message-" + index));
        }

        List<ChatMessage> messages = chatMemoryService.getMessages(sessionId);

        assertThat(messages).hasSize(10);
        assertThat(messages.getFirst().content()).isEqualTo("message-3");
        assertThat(messages.getLast().content()).isEqualTo("message-12");
    }
}

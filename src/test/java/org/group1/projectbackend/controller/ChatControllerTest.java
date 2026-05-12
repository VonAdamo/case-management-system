package org.group1.projectbackend.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.group1.projectbackend.dto.chat.ChatResponse;
import org.group1.projectbackend.exception.AiServiceTimeoutException;
import org.group1.projectbackend.exception.AiServiceUnavailableException;
import org.group1.projectbackend.exception.GlobalExceptionHandler;
import org.group1.projectbackend.exception.OpenAiApiException;
import org.group1.projectbackend.service.ChatService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(ChatController.class)
@Import(GlobalExceptionHandler.class)
class ChatControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ChatService chatService;

    @Test
    @WithMockUser(roles = "USER")
    void shouldReturnChatResponse() throws Exception {
        ChatResponse response = new ChatResponse(
                "Here is a helpful answer.",
                "agent",
                "session-123"
        );

        when(chatService.chat(any())).thenReturn(response);

        mockMvc.perform(post("/api/v1/chat")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "personality": "agent",
                                  "message": "How do I reset a locked account?",
                                  "sessionId": "session-123"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.response").value("Here is a helpful answer."))
                .andExpect(jsonPath("$.personality").value("agent"))
                .andExpect(jsonPath("$.sessionId").value("session-123"));
    }

    @Test
    @WithMockUser(roles = "USER")
    void shouldReturnBadRequestForInvalidBody() throws Exception {
        mockMvc.perform(post("/api/v1/chat")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "message": ""
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Request validation failed"))
                .andExpect(jsonPath("$.fieldErrors.message").exists());
    }

    @Test
    @WithMockUser(roles = "USER")
    void shouldAllowMissingPersonalityAndReturnResolvedValue() throws Exception {
        ChatResponse response = new ChatResponse(
                "Here is a helpful answer.",
                "agent",
                "session-123"
        );

        when(chatService.chat(any())).thenReturn(response);

        mockMvc.perform(post("/api/v1/chat")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "message": "How do I reset a locked account?",
                                  "sessionId": "session-123"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.personality").value("agent"));
    }

    @Test
    @WithMockUser(roles = "USER")
    void shouldAllowMissingSessionIdAndReturnGeneratedValue() throws Exception {
        ChatResponse response = new ChatResponse(
                "Here is a helpful answer.",
                "agent",
                "generated-session-id"
        );

        when(chatService.chat(any())).thenReturn(response);

        mockMvc.perform(post("/api/v1/chat")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "personality": "agent",
                                  "message": "How do I reset a locked account?"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.sessionId").value("generated-session-id"));
    }

    @Test
    @WithMockUser(roles = "USER")
    void shouldReturnBadRequestForUnsupportedPersonality() throws Exception {
        mockMvc.perform(post("/api/v1/chat")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "personality": "unsupported-personality",
                                  "message": "How do I reset a locked account?"
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Request validation failed"))
                .andExpect(jsonPath("$.fieldErrors.personality").exists());
    }

    @Test
    @WithMockUser(roles = "USER")
    void shouldReturnServiceUnavailableWhenAiServiceCannotBeReached() throws Exception {
        when(chatService.chat(any())).thenThrow(
                new AiServiceUnavailableException("The AI service could not be reached. Please try again later.")
        );

        mockMvc.perform(post("/api/v1/chat")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "personality": "customer-service",
                                  "message": "How do I reset a locked account?"
                                }
                                """))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.status").value(503))
                .andExpect(jsonPath("$.error").value("AI service unavailable"))
                .andExpect(jsonPath("$.message").value("The AI service could not be reached. Please try again later."));
    }

    @Test
    @WithMockUser(roles = "USER")
    void shouldReturnGatewayTimeoutWhenAiServiceTimesOut() throws Exception {
        when(chatService.chat(any())).thenThrow(
                new AiServiceTimeoutException("The AI service timed out. Please try again later.")
        );

        mockMvc.perform(post("/api/v1/chat")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "personality": "technical-support",
                                  "message": "How do I reset a locked account?"
                                }
                                """))
                .andExpect(status().isGatewayTimeout())
                .andExpect(jsonPath("$.status").value(504))
                .andExpect(jsonPath("$.error").value("AI service timeout"))
                .andExpect(jsonPath("$.message").value("The AI service timed out. Please try again later."));
    }

    @Test
    @WithMockUser(roles = "USER")
    void shouldReturnBadGatewayWhenOpenAiReturnsError() throws Exception {
        when(chatService.chat(any())).thenThrow(
                new OpenAiApiException("The AI service returned an error. Please try again later.")
        );

        mockMvc.perform(post("/api/v1/chat")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "personality": "agent",
                                  "message": "How do I reset a locked account?"
                                }
                                """))
                .andExpect(status().isBadGateway())
                .andExpect(jsonPath("$.status").value(502))
                .andExpect(jsonPath("$.error").value("AI service error"))
                .andExpect(jsonPath("$.message").value("The AI service returned an error. Please try again later."));
    }

    @Test
    void shouldReturnUnauthorizedWithoutAuthentication() throws Exception {
        mockMvc.perform(post("/api/v1/chat")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "personality": "technical-support",
                                  "message": "How do I reset a locked account?",
                                  "sessionId": "session-123"
                                }
                                """))
                .andExpect(status().isUnauthorized());
    }
}

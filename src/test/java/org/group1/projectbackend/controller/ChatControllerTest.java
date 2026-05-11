package org.group1.projectbackend.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.group1.projectbackend.dto.chat.ChatResponse;
import org.group1.projectbackend.exception.GlobalExceptionHandler;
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
                "helper",
                "session-123"
        );

        when(chatService.chat(any())).thenReturn(response);

        mockMvc.perform(post("/api/v1/chat")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "personality": "helper",
                                  "message": "How do I reset a locked account?",
                                  "sessionId": "session-123"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.response").value("Here is a helpful answer."))
                .andExpect(jsonPath("$.personality").value("helper"))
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
                "helper",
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
                .andExpect(jsonPath("$.personality").value("helper"));
    }

    @Test
    @WithMockUser(roles = "USER")
    void shouldAllowMissingSessionIdAndReturnGeneratedValue() throws Exception {
        ChatResponse response = new ChatResponse(
                "Here is a helpful answer.",
                "helper",
                "generated-session-id"
        );

        when(chatService.chat(any())).thenReturn(response);

        mockMvc.perform(post("/api/v1/chat")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "personality": "helper",
                                  "message": "How do I reset a locked account?"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.sessionId").value("generated-session-id"));
    }

    @Test
    void shouldReturnUnauthorizedWithoutAuthentication() throws Exception {
        mockMvc.perform(post("/api/v1/chat")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "personality": "coder",
                                  "message": "How do I reset a locked account?",
                                  "sessionId": "session-123"
                                }
                                """))
                .andExpect(status().isUnauthorized());
    }
}

package org.group1.projectbackend.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.group1.projectbackend.dto.chat.ChatRequest;
import org.group1.projectbackend.dto.chat.ChatResponse;
import org.group1.projectbackend.service.ChatService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/chat")
@Tag(name = "Chat", description = "AI chat endpoint with session memory and supported personalities: agent, customer-service, technical-support.")
public class ChatController {

    private final ChatService chatService;

    public ChatController(ChatService chatService) {
        this.chatService = chatService;
    }

    @PostMapping
    @Operation(
            summary = "Send a chat message",
            description = "Accepts a chat message, resolves the assistant personality, loads previous session history, sends the request to OpenAI, and returns the assistant response.",
            responses = {
                    @ApiResponse(
                            responseCode = "200",
                            description = "Chat response generated successfully",
                            content = @Content(
                                    mediaType = "application/json",
                                    schema = @Schema(implementation = ChatResponse.class),
                                    examples = @ExampleObject(
                                            name = "Successful response",
                                            value = """
                                                    {
                                                      "response": "To reset a locked account, unlock the user and send a password reset link.",
                                                      "personality": "agent",
                                                      "sessionId": "9b8f7b30-9b26-4f10-87c8-344f291f0fd4"
                                                    }
                                                    """
                                    )
                            )
                    ),
                    @ApiResponse(
                            responseCode = "400",
                            description = "Request validation failed"
                    ),
                    @ApiResponse(
                            responseCode = "502",
                            description = "OpenAI request failed"
                    )
            }
    )
    @io.swagger.v3.oas.annotations.parameters.RequestBody(
            required = true,
            description = "Chat request payload",
            content = @Content(
                    mediaType = "application/json",
                    schema = @Schema(implementation = ChatRequest.class),
                    examples = @ExampleObject(
                            name = "Chat request",
                            value = """
                                    {
                                      "personality": "agent",
                                      "message": "How do I reset a locked account?",
                                      "sessionId": "9b8f7b30-9b26-4f10-87c8-344f291f0fd4"
                                    }
                                    """
                    )
            )
    )
    public ResponseEntity<ChatResponse> chat(@Valid @RequestBody ChatRequest request) {
        ChatResponse response = chatService.chat(request);
        return ResponseEntity.ok(response);
    }
}

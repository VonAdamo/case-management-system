package org.group1.projectbackend.dto.chat;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ChatRequest(
        @Size(max = 50, message = "Personality must be at most 50 characters")
        String personality,

        @NotBlank(message = "Message cannot be empty")
        @Size(min = 1, max = 2000, message = "Message must be between 1 and 2000 characters")
        String message,

        @Size(max = 100, message = "SessionId must be at most 100 characters")
        String sessionId
) {
}

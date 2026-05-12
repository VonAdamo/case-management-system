package org.group1.projectbackend.dto.chat;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record ChatRequest(
        @Schema(
                description = "Chooses the assistant personality. Supported values: agent, customer-service, technical-support. Defaults to agent if omitted.",
                example = "agent",
                allowableValues = {"agent", "customer-service", "technical-support"}
        )
        @Pattern(
                regexp = "agent|customer-service|technical-support",
                message = "Personality must be one of: agent, customer-service, technical-support"
        )
        @Size(max = 50, message = "Personality must be at most 50 characters")
        String personality,

        @Schema(
                description = "The user's current chat message.",
                example = "How do I reset a locked account?"
        )
        @NotBlank(message = "Message cannot be empty")
        @Size(min = 1, max = 2000, message = "Message must be between 1 and 2000 characters")
        String message,

        @Schema(
                description = "Session identifier used to continue an existing conversation. If omitted, the backend creates a new UUID.",
                example = "9b8f7b30-9b26-4f10-87c8-344f291f0fd4"
        )
        @Size(max = 100, message = "SessionId must be at most 100 characters")
        String sessionId
) {
}

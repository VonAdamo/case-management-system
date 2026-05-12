package org.group1.projectbackend.dto.chat;

import io.swagger.v3.oas.annotations.media.Schema;

public record ChatResponse(
        @Schema(
                description = "Assistant response text.",
                example = "To reset a locked account, unlock the user and send a password reset link."
        )
        String response,
        @Schema(
                description = "Resolved assistant personality used for the response.",
                example = "agent",
                allowableValues = {"agent", "customer-service", "technical-support"}
        )
        String personality,
        @Schema(
                description = "Conversation session identifier.",
                example = "9b8f7b30-9b26-4f10-87c8-344f291f0fd4"
        )
        String sessionId
) {
}

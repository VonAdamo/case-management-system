package org.group1.projectbackend.dto.chat;

public record ChatResponse(
        String response,
        String personality,
        String sessionId
) {
}

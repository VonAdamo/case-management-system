package org.group1.projectbackend.dto.openai;

public record OpenAiInputMessage(
        String type,
        String role,
        String content
) {

    public static OpenAiInputMessage fromText(String role, String text) {
        return new OpenAiInputMessage(
                "message",
                role,
                text
        );
    }
}

package org.group1.projectbackend.dto.openai;

import java.util.List;

public record OpenAiInputMessage(
        String type,
        String role,
        List<OpenAiInputText> content
) {

    public static OpenAiInputMessage fromText(String role, String text) {
        return new OpenAiInputMessage(
                "message",
                role,
                List.of(OpenAiInputText.fromText(text))
        );
    }
}

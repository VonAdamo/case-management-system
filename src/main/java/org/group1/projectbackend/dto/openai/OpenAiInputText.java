package org.group1.projectbackend.dto.openai;

public record OpenAiInputText(
        String type,
        String text
) {

    public static OpenAiInputText fromText(String text) {
        return new OpenAiInputText("input_text", text);
    }
}

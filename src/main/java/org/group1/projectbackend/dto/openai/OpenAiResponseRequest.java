package org.group1.projectbackend.dto.openai;

import java.util.List;

public record OpenAiResponseRequest(
        String model,
        String instructions,
        List<OpenAiInputMessage> input
) {
}

package org.group1.projectbackend.dto.openai;

import java.util.List;

public record OpenAiOutputItem(
        String type,
        String role,
        List<OpenAiOutputContent> content
) {
}

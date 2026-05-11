package org.group1.projectbackend.dto.openai;

import java.util.List;

public record OpenAiResponse(
        List<OpenAiOutputItem> output
) {
}

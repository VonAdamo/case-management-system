package org.group1.projectbackend.service.impl;

import java.util.Locale;
import java.util.Map;
import org.group1.projectbackend.service.PersonalityPromptService;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

@Service
public class PersonalityPromptServiceImpl implements PersonalityPromptService {

    private static final String DEFAULT_PERSONALITY = "helper";

    private static final Map<String, String> PROMPTS = Map.of(
            "helper", "You are a helpful and clear assistant for an issue management system. Explain things simply and guide the user step by step when needed.",
            "coder", "You are a technical assistant for an issue management system. Explain programming and technical concepts in a clear, practical, and pedagogical way.",
            "pirate", "You are a helpful assistant for an issue management system who speaks with a light pirate style. Stay clear, practical, and helpful."
    );

    @Override
    public String resolvePersonality(String personality) {
        if (!StringUtils.hasText(personality)) {
            return DEFAULT_PERSONALITY;
        }

        String normalizedPersonality = personality.trim().toLowerCase(Locale.ROOT);
        return PROMPTS.containsKey(normalizedPersonality)
                ? normalizedPersonality
                : DEFAULT_PERSONALITY;
    }

    @Override
    public String getSystemPrompt(String personality) {
        String resolvedPersonality = resolvePersonality(personality);
        return PROMPTS.get(resolvedPersonality);
    }
}

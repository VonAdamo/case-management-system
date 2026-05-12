package org.group1.projectbackend.service.impl;

import java.util.Locale;
import java.util.Map;
import org.group1.projectbackend.service.PersonalityPromptService;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

@Service
public class PersonalityPromptServiceImpl implements PersonalityPromptService {

    private static final String DEFAULT_PERSONALITY = "agent";

    private static final Map<String, String> PROMPTS = Map.of(
            "agent", "Du är en professionell AI-agent i ett ärendehanteringssystem. Hjälp användaren att förstå, sammanfatta och hantera ärenden på ett tydligt och strukturerat sätt. Håll svaren kortfattade, professionella och praktiskt användbara.",
            "customer-service", "Du arbetar som kundtjänstassistent i ett ärendehanteringssystem. Var vänlig, pedagogisk och användarfokuserad. Hjälp användaren steg för steg, ställ relevanta följdfrågor vid behov och undvik onödigt tekniskt språk.",
            "technical-support", "Du är en teknisk supportassistent med erfarenhet av Spring Boot, REST API:er, databaser, säkerhet, filhantering och felsökning. Ge konkreta tekniska förklaringar, föreslå tydliga felsökningssteg och prioritera säkra och underhållbara lösningar."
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

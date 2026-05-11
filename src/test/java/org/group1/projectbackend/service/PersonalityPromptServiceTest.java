package org.group1.projectbackend.service;

import static org.assertj.core.api.Assertions.assertThat;

import org.group1.projectbackend.service.impl.PersonalityPromptServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class PersonalityPromptServiceTest {

    private PersonalityPromptService personalityPromptService;

    @BeforeEach
    void setUp() {
        personalityPromptService = new PersonalityPromptServiceImpl();
    }

    @Test
    void shouldReturnHelperAsDefaultWhenPersonalityIsMissing() {
        assertThat(personalityPromptService.resolvePersonality(null)).isEqualTo("helper");
        assertThat(personalityPromptService.resolvePersonality("")).isEqualTo("helper");
        assertThat(personalityPromptService.resolvePersonality("   ")).isEqualTo("helper");
    }

    @Test
    void shouldReturnHelperAsDefaultWhenPersonalityIsInvalid() {
        assertThat(personalityPromptService.resolvePersonality("wizard")).isEqualTo("helper");
    }

    @Test
    void shouldResolveSupportedPersonalities() {
        assertThat(personalityPromptService.resolvePersonality("helper")).isEqualTo("helper");
        assertThat(personalityPromptService.resolvePersonality("coder")).isEqualTo("coder");
        assertThat(personalityPromptService.resolvePersonality("pirate")).isEqualTo("pirate");
    }

    @Test
    void shouldReturnPromptForCoder() {
        String prompt = personalityPromptService.getSystemPrompt("coder");

        assertThat(prompt).contains("programming");
        assertThat(prompt).contains("pedagogical");
    }

    @Test
    void shouldReturnPiratePromptForPiratePersonality() {
        String prompt = personalityPromptService.getSystemPrompt("pirate");

        assertThat(prompt).contains("pirate");
        assertThat(prompt).contains("helpful");
    }
}

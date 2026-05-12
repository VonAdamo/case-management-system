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
    void shouldReturnAgentAsDefaultWhenPersonalityIsMissing() {
        assertThat(personalityPromptService.resolvePersonality(null)).isEqualTo("agent");
        assertThat(personalityPromptService.resolvePersonality("")).isEqualTo("agent");
        assertThat(personalityPromptService.resolvePersonality("   ")).isEqualTo("agent");
    }

    @Test
    void shouldReturnAgentAsDefaultWhenPersonalityIsInvalid() {
        assertThat(personalityPromptService.resolvePersonality("wizard")).isEqualTo("agent");
    }

    @Test
    void shouldResolveSupportedPersonalities() {
        assertThat(personalityPromptService.resolvePersonality("agent")).isEqualTo("agent");
        assertThat(personalityPromptService.resolvePersonality("customer-service")).isEqualTo("customer-service");
        assertThat(personalityPromptService.resolvePersonality("technical-support")).isEqualTo("technical-support");
    }

    @Test
    void shouldReturnPromptForCustomerService() {
        String prompt = personalityPromptService.getSystemPrompt("customer-service");

        assertThat(prompt).contains("kundtjänstassistent");
        assertThat(prompt).contains("användarfokuserad");
    }

    @Test
    void shouldReturnPromptForTechnicalSupport() {
        String prompt = personalityPromptService.getSystemPrompt("technical-support");

        assertThat(prompt).contains("Spring Boot");
        assertThat(prompt).contains("felsökning");
    }
}

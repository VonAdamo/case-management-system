package org.group1.projectbackend.service;

public interface PersonalityPromptService {

    String resolvePersonality(String personality);

    String getSystemPrompt(String personality);
}

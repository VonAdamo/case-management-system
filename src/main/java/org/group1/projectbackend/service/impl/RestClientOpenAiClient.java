package org.group1.projectbackend.service.impl;

import java.util.ArrayList;
import java.util.List;
import org.group1.projectbackend.config.OpenAiProperties;
import org.group1.projectbackend.dto.chat.ChatMessage;
import org.group1.projectbackend.dto.openai.OpenAiInputMessage;
import org.group1.projectbackend.dto.openai.OpenAiOutputContent;
import org.group1.projectbackend.dto.openai.OpenAiOutputItem;
import org.group1.projectbackend.dto.openai.OpenAiResponse;
import org.group1.projectbackend.dto.openai.OpenAiResponseRequest;
import org.group1.projectbackend.exception.ChatServiceException;
import org.group1.projectbackend.service.OpenAiClient;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

@Service
public class RestClientOpenAiClient implements OpenAiClient {

    private final RestClient openAiRestClient;
    private final OpenAiProperties openAiProperties;

    public RestClientOpenAiClient(RestClient openAiRestClient, OpenAiProperties openAiProperties) {
        this.openAiRestClient = openAiRestClient;
        this.openAiProperties = openAiProperties;
    }

    @Override
    public String generateResponse(String systemPrompt, String userMessage, List<ChatMessage> history) {
        if (!StringUtils.hasText(openAiProperties.getApiKey())) {
            throw new ChatServiceException("OpenAI API key is missing. Set the OPENAI_API_KEY environment variable.");
        }

        try {
            OpenAiResponse response = openAiRestClient.post()
                    .uri("/responses")
                    .contentType(MediaType.APPLICATION_JSON)
                    .header("Authorization", "Bearer " + openAiProperties.getApiKey())
                    .body(new OpenAiResponseRequest(
                            openAiProperties.getModel(),
                            systemPrompt,
                            buildInputMessages(history, userMessage)
                    ))
                    .retrieve()
                    .body(OpenAiResponse.class);

            return extractTextResponse(response);
        } catch (RestClientException ex) {
            throw new ChatServiceException("Failed to fetch response from OpenAI", ex);
        }
    }

    private List<OpenAiInputMessage> buildInputMessages(List<ChatMessage> history, String userMessage) {
        List<OpenAiInputMessage> inputMessages = new ArrayList<>();

        for (ChatMessage message : history) {
            inputMessages.add(OpenAiInputMessage.fromText(message.role(), message.content()));
        }

        inputMessages.add(OpenAiInputMessage.fromText("user", userMessage));
        return inputMessages;
    }

    private String extractTextResponse(OpenAiResponse response) {
        if (response == null || response.output() == null || response.output().isEmpty()) {
            throw new ChatServiceException("OpenAI returned an empty response");
        }

        for (OpenAiOutputItem outputItem : response.output()) {
            if (!"message".equals(outputItem.type()) || outputItem.content() == null) {
                continue;
            }

            for (OpenAiOutputContent content : outputItem.content()) {
                if ("output_text".equals(content.type()) && StringUtils.hasText(content.text())) {
                    return content.text();
                }
            }
        }

        throw new ChatServiceException("OpenAI response did not contain any text output");
    }
}

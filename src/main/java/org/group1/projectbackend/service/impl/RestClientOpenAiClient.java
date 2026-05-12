package org.group1.projectbackend.service.impl;

import java.util.ArrayList;
import java.util.List;
import java.net.SocketTimeoutException;
import java.util.Set;
import org.group1.projectbackend.config.OpenAiProperties;
import org.group1.projectbackend.dto.chat.ChatMessage;
import org.group1.projectbackend.dto.openai.OpenAiInputMessage;
import org.group1.projectbackend.dto.openai.OpenAiOutputContent;
import org.group1.projectbackend.dto.openai.OpenAiOutputItem;
import org.group1.projectbackend.dto.openai.OpenAiResponse;
import org.group1.projectbackend.dto.openai.OpenAiResponseRequest;
import org.group1.projectbackend.exception.AiServiceTimeoutException;
import org.group1.projectbackend.exception.AiServiceUnavailableException;
import org.group1.projectbackend.exception.ChatServiceException;
import org.group1.projectbackend.exception.OpenAiApiException;
import org.group1.projectbackend.service.OpenAiClient;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClientResponseException;

@Service
public class RestClientOpenAiClient implements OpenAiClient {

    private static final int MAX_ATTEMPTS = 3;
    private static final long INITIAL_BACKOFF_MILLIS = 250L;
    private static final Set<Integer> RETRYABLE_STATUS_CODES = Set.of(429, 502, 503);

    private final RestClient openAiRestClient;
    private final OpenAiProperties openAiProperties;
    private final BackoffSleeper backoffSleeper;

    @Autowired
    public RestClientOpenAiClient(RestClient openAiRestClient, OpenAiProperties openAiProperties) {
        this(openAiRestClient, openAiProperties, millis -> {
            try {
                Thread.sleep(millis);
            } catch (InterruptedException ex) {
                Thread.currentThread().interrupt();
                throw new AiServiceUnavailableException("Retry interrupted while waiting to call the AI service again.", ex);
            }
        });
    }

    public RestClientOpenAiClient(
            RestClient openAiRestClient,
            OpenAiProperties openAiProperties,
            BackoffSleeper backoffSleeper
    ) {
        this.openAiRestClient = openAiRestClient;
        this.openAiProperties = openAiProperties;
        this.backoffSleeper = backoffSleeper;
    }

    @Override
    public String generateResponse(String systemPrompt, String userMessage, List<ChatMessage> history) {
        if (!StringUtils.hasText(openAiProperties.getApiKey())) {
            throw new ChatServiceException("OpenAI API key is missing. Set the OPENAI_API_KEY environment variable.");
        }

        for (int attempt = 1; attempt <= MAX_ATTEMPTS; attempt++) {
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
            } catch (ResourceAccessException ex) {
                boolean timeout = isTimeoutException(ex);

                if (attempt < MAX_ATTEMPTS) {
                    sleepBeforeRetry(attempt);
                    continue;
                }

                if (timeout) {
                    throw new AiServiceTimeoutException(
                            "The AI service timed out after multiple attempts. Please try again later.",
                            ex
                    );
                }

                throw new AiServiceUnavailableException(
                        "The AI service could not be reached after multiple attempts. Please try again later.",
                        ex
                );
            } catch (RestClientResponseException ex) {
                if (shouldRetryStatusCode(ex.getStatusCode().value()) && attempt < MAX_ATTEMPTS) {
                    sleepBeforeRetry(attempt);
                    continue;
                }

                throw new OpenAiApiException(
                        "The AI service returned an error. Please try again later.",
                        ex
                );
            } catch (RestClientException ex) {
                if (attempt < MAX_ATTEMPTS) {
                    sleepBeforeRetry(attempt);
                    continue;
                }

                throw new AiServiceUnavailableException(
                        "The AI service could not be reached after multiple attempts. Please try again later.",
                        ex
                );
            }
        }

        throw new AiServiceUnavailableException(
                "The AI service could not be reached after multiple attempts. Please try again later."
        );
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

    private boolean isTimeoutException(Throwable throwable) {
        Throwable current = throwable;

        while (current != null) {
            if (current instanceof SocketTimeoutException) {
                return true;
            }

            String simpleName = current.getClass().getSimpleName();
            if ("HttpTimeoutException".equals(simpleName)) {
                return true;
            }

            current = current.getCause();
        }

        return false;
    }

    private boolean shouldRetryStatusCode(int statusCode) {
        return RETRYABLE_STATUS_CODES.contains(statusCode);
    }

    private void sleepBeforeRetry(int attempt) {
        long delay = INITIAL_BACKOFF_MILLIS * (1L << (attempt - 1));
        backoffSleeper.sleep(delay);
    }

    @FunctionalInterface
    public interface BackoffSleeper {
        void sleep(long millis);
    }
}

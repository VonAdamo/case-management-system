package org.group1.projectbackend.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.http.HttpHeaders.AUTHORIZATION;
import static org.springframework.http.HttpMethod.POST;
import static org.springframework.http.HttpStatus.BAD_REQUEST;
import static org.springframework.http.HttpStatus.SERVICE_UNAVAILABLE;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;

import java.net.SocketTimeoutException;
import java.util.List;
import org.group1.projectbackend.config.OpenAiProperties;
import org.group1.projectbackend.dto.chat.ChatMessage;
import org.group1.projectbackend.exception.AiServiceTimeoutException;
import org.group1.projectbackend.exception.ChatServiceException;
import org.group1.projectbackend.service.impl.RestClientOpenAiClient;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.ResourceAccessException;

class RestClientOpenAiClientTest {

    private OpenAiProperties openAiProperties;
    private MockRestServiceServer mockServer;
    private OpenAiClient openAiClient;

    @BeforeEach
    void setUp() {
        openAiProperties = new OpenAiProperties();
        openAiProperties.setApiKey("test-api-key");
        openAiProperties.setBaseUrl("https://api.openai.com/v1");
        openAiProperties.setModel("gpt-4.1-mini");

        RestClient.Builder builder = RestClient.builder()
                .baseUrl(openAiProperties.getBaseUrl());

        mockServer = MockRestServiceServer.bindTo(builder).build();
        openAiClient = new RestClientOpenAiClient(builder.build(), openAiProperties, millis -> { });
    }

    @Test
    void shouldCallResponsesApiWithHistoryAndReturnTextOutput() {
        mockServer.expect(requestTo("https://api.openai.com/v1/responses"))
                .andExpect(method(POST))
                .andExpect(header(AUTHORIZATION, "Bearer test-api-key"))
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(content().json("""
                        {
                          "model": "gpt-4.1-mini",
                          "instructions": "You are a helpful assistant.",
                          "input": [
                            {
                              "type": "message",
                              "role": "user",
                              "content": [
                                {
                                  "type": "input_text",
                                  "text": "First question"
                                }
                              ]
                            },
                            {
                              "type": "message",
                              "role": "assistant",
                              "content": [
                                {
                                  "type": "input_text",
                                  "text": "First answer"
                                }
                              ]
                            },
                            {
                              "type": "message",
                              "role": "user",
                              "content": [
                                {
                                  "type": "input_text",
                                  "text": "Second question"
                                }
                              ]
                            }
                          ]
                        }
                        """))
                .andRespond(withSuccess("""
                        {
                          "output": [
                            {
                              "type": "message",
                              "role": "assistant",
                              "content": [
                                {
                                  "type": "output_text",
                                  "text": "Second answer"
                                }
                              ]
                            }
                          ]
                        }
                        """, MediaType.APPLICATION_JSON));

        String response = openAiClient.generateResponse(
                "You are a helpful assistant.",
                "Second question",
                List.of(
                        new ChatMessage("user", "First question"),
                        new ChatMessage("assistant", "First answer")
                )
        );

        assertThat(response).isEqualTo("Second answer");
        mockServer.verify();
    }

    @Test
    void shouldThrowClearErrorWhenApiKeyIsMissing() {
        openAiProperties.setApiKey("");

        assertThatThrownBy(() -> openAiClient.generateResponse(
                "You are a helpful assistant.",
                "Question",
                List.of()
        ))
                .isInstanceOf(ChatServiceException.class)
                .hasMessage("OpenAI API key is missing. Set the OPENAI_API_KEY environment variable.");
    }

    @Test
    void shouldThrowWhenOpenAiResponseHasNoTextOutput() {
        mockServer.expect(requestTo("https://api.openai.com/v1/responses"))
                .andExpect(method(POST))
                .andRespond(withSuccess("""
                        {
                          "output": [
                            {
                              "type": "message",
                              "role": "assistant",
                              "content": []
                            }
                          ]
                        }
                        """, MediaType.APPLICATION_JSON));

        assertThatThrownBy(() -> openAiClient.generateResponse(
                "You are a helpful assistant.",
                "Question",
                List.of()
        ))
                .isInstanceOf(ChatServiceException.class)
                .hasMessage("OpenAI response did not contain any text output");
    }

    @Test
    void shouldRetryOn503AndEventuallyReturnResponse() {
        mockServer.expect(requestTo("https://api.openai.com/v1/responses"))
                .andExpect(method(POST))
                .andRespond(withStatus(SERVICE_UNAVAILABLE));

        mockServer.expect(requestTo("https://api.openai.com/v1/responses"))
                .andExpect(method(POST))
                .andRespond(withSuccess("""
                        {
                          "output": [
                            {
                              "type": "message",
                              "role": "assistant",
                              "content": [
                                {
                                  "type": "output_text",
                                  "text": "Recovered answer"
                                }
                              ]
                            }
                          ]
                        }
                        """, MediaType.APPLICATION_JSON));

        String response = openAiClient.generateResponse(
                "You are a helpful assistant.",
                "Question",
                List.of()
        );

        assertThat(response).isEqualTo("Recovered answer");
        mockServer.verify();
    }

    @Test
    void shouldRetryOnTimeoutAndFailAfterMaxAttempts() {
        mockServer.expect(requestTo("https://api.openai.com/v1/responses"))
                .andExpect(method(POST))
                .andRespond(request -> {
                    throw new ResourceAccessException("timeout", new SocketTimeoutException("Read timed out"));
                });

        mockServer.expect(requestTo("https://api.openai.com/v1/responses"))
                .andExpect(method(POST))
                .andRespond(request -> {
                    throw new ResourceAccessException("timeout", new SocketTimeoutException("Read timed out"));
                });

        mockServer.expect(requestTo("https://api.openai.com/v1/responses"))
                .andExpect(method(POST))
                .andRespond(request -> {
                    throw new ResourceAccessException("timeout", new SocketTimeoutException("Read timed out"));
                });

        assertThatThrownBy(() -> openAiClient.generateResponse(
                "You are a helpful assistant.",
                "Question",
                List.of()
        ))
                .isInstanceOf(AiServiceTimeoutException.class)
                .hasMessage("The AI service timed out after multiple attempts. Please try again later.");

        mockServer.verify();
    }

    @Test
    void shouldNotRetryOnNonRetryableStatusCode() {
        mockServer.expect(requestTo("https://api.openai.com/v1/responses"))
                .andExpect(method(POST))
                .andRespond(withStatus(BAD_REQUEST));

        assertThatThrownBy(() -> openAiClient.generateResponse(
                "You are a helpful assistant.",
                "Question",
                List.of()
        ))
                .isInstanceOf(ChatServiceException.class)
                .hasMessage("The AI service returned an error. Please try again later.");

        mockServer.verify();
    }
}

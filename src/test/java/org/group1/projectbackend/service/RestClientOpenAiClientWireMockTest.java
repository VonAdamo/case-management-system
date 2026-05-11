package org.group1.projectbackend.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.equalTo;
import static com.github.tomakehurst.wiremock.client.WireMock.matchingJsonPath;
import static com.github.tomakehurst.wiremock.client.WireMock.okJson;
import static com.github.tomakehurst.wiremock.client.WireMock.post;
import static com.github.tomakehurst.wiremock.client.WireMock.postRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.stubFor;
import static com.github.tomakehurst.wiremock.client.WireMock.urlEqualTo;
import static com.github.tomakehurst.wiremock.client.WireMock.verify;

import java.util.List;
import org.group1.projectbackend.config.OpenAiProperties;
import org.group1.projectbackend.dto.chat.ChatMessage;
import org.group1.projectbackend.exception.ChatServiceException;
import org.group1.projectbackend.service.impl.RestClientOpenAiClient;
import org.junit.jupiter.api.Test;
import org.springframework.web.client.RestClient;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import com.github.tomakehurst.wiremock.junit5.WireMockRuntimeInfo;
import com.github.tomakehurst.wiremock.junit5.WireMockTest;

@WireMockTest
class RestClientOpenAiClientWireMockTest {

    @Test
    void shouldCallOpenAiAndReturnSuccessfulResponse(WireMockRuntimeInfo wireMockRuntimeInfo) {
        stubFor(post("/v1/responses")
                .withHeader("Authorization", equalTo("Bearer test-api-key"))
                .withRequestBody(matchingJsonPath("$.model", equalTo("gpt-4.1-mini")))
                .withRequestBody(matchingJsonPath("$.instructions", equalTo("You are a helpful assistant.")))
                .withRequestBody(matchingJsonPath("$.input[0].role", equalTo("user")))
                .willReturn(okJson("""
                        {
                          "output": [
                            {
                              "type": "message",
                              "role": "assistant",
                              "content": [
                                {
                                  "type": "output_text",
                                  "text": "Successful answer"
                                }
                              ]
                            }
                          ]
                        }
                        """)));

        OpenAiClient openAiClient = createClient(wireMockRuntimeInfo);

        String response = openAiClient.generateResponse(
                "You are a helpful assistant.",
                "Question",
                List.of()
        );

        assertThat(response).isEqualTo("Successful answer");
        verify(postRequestedFor(urlEqualTo("/v1/responses")));
    }

    @Test
    void shouldRetryOn429AndEventuallySucceed(WireMockRuntimeInfo wireMockRuntimeInfo) {
        stubFor(post("/v1/responses")
                .inScenario("retry-429")
                .whenScenarioStateIs("Started")
                .willReturn(aResponse().withStatus(429))
                .willSetStateTo("second-attempt"));

        stubFor(post("/v1/responses")
                .inScenario("retry-429")
                .whenScenarioStateIs("second-attempt")
                .willReturn(okJson("""
                        {
                          "output": [
                            {
                              "type": "message",
                              "role": "assistant",
                              "content": [
                                {
                                  "type": "output_text",
                                  "text": "Recovered after 429"
                                }
                              ]
                            }
                          ]
                        }
                        """)));

        OpenAiClient openAiClient = createClient(wireMockRuntimeInfo);

        String response = openAiClient.generateResponse(
                "You are a helpful assistant.",
                "Question",
                List.of()
        );

        assertThat(response).isEqualTo("Recovered after 429");
        verify(2, postRequestedFor(urlEqualTo("/v1/responses")));
    }

    @Test
    void shouldRetryOn503AndFailAfterMaxAttempts(WireMockRuntimeInfo wireMockRuntimeInfo) {
        stubFor(post("/v1/responses")
                .willReturn(aResponse().withStatus(503)));

        OpenAiClient openAiClient = createClient(wireMockRuntimeInfo);

        assertThatThrownBy(() -> openAiClient.generateResponse(
                "You are a helpful assistant.",
                "Question",
                List.of()
        ))
                .isInstanceOf(ChatServiceException.class)
                .hasMessage("The AI service returned an error. Please try again later.");

        verify(3, postRequestedFor(urlEqualTo("/v1/responses")));
    }

    private OpenAiClient createClient(WireMockRuntimeInfo wireMockRuntimeInfo) {
        OpenAiProperties properties = new OpenAiProperties();
        properties.setApiKey("test-api-key");
        properties.setBaseUrl(wireMockRuntimeInfo.getHttpBaseUrl() + "/v1");
        properties.setModel("gpt-4.1-mini");

        SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();

        return new RestClientOpenAiClient(
                RestClient.builder()
                        .requestFactory(requestFactory)
                        .baseUrl(properties.getBaseUrl())
                        .build(),
                properties,
                millis -> { }
        );
    }
}

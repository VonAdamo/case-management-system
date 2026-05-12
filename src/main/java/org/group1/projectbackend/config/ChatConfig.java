package org.group1.projectbackend.config;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;

@Configuration
@EnableConfigurationProperties(OpenAiProperties.class)
public class ChatConfig {

    @Bean
    public RestClient.Builder restClientBuilder() {
        return RestClient.builder();
    }

    @Bean
    public RestClient openAiRestClient(RestClient.Builder restClientBuilder, OpenAiProperties properties) {
        return restClientBuilder.clone()
                .baseUrl(properties.getBaseUrl())
                .build();
    }
}


package com.backend.auth.verification;

import java.util.Map;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

@Service
public class EmailValidationClient {

    private final RestClient restClient;
    private final String apiKey;

    public EmailValidationClient(
            @Value("${email.validation.api-key}") String apiKey) {

        this.apiKey = apiKey;

        this.restClient = RestClient.builder()
                .baseUrl("https://api.email-validation.org")
                .build();
    }

    public String validate(String email) {

        Map<?, ?> response = restClient.post()
                .uri("/v1/validate")
                .contentType(MediaType.APPLICATION_JSON)
                .header("Authorization", "Bearer " + apiKey)
                .body(Map.of(
                        "email", email,
                        "timeout", 6
                ))
                .retrieve()
                .body(Map.class);

        if (response == null || response.get("status") == null) {
            return "unknown";
        }

        return response.get("status").toString();
    }
}

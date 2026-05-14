package com.autodoc.llm;

import com.autodoc.config.AutodocProperties;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;

public class GenericPromptClient implements LlmClient {
    private final AutodocProperties properties;
    private final HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10))
            .build();

    public GenericPromptClient(AutodocProperties properties) {
        this.properties = properties;
    }

    @Override
    public String summarize(String prompt) {
        if (properties.getLlm().getEndpoint() == null || properties.getLlm().getEndpoint().isBlank()) {
            return "LLM endpoint not configured. Summary omitted.";
        }
        try {
            String payload = "{"
                    + "\"model\":\"" + properties.getLlm().getModel() + "\","
                    + "\"prompt\":" + jsonEscape(prompt) + ","
                    + "\"max_tokens\":" + properties.getLlm().getMaxTokens() + ","
                    + "\"temperature\":" + properties.getLlm().getTemperature()
                    + "}";

            HttpRequest.Builder builder = HttpRequest.newBuilder()
                    .uri(URI.create(properties.getLlm().getEndpoint()))
                    .timeout(Duration.ofSeconds(60))
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(payload, StandardCharsets.UTF_8));

            if (properties.getLlm().getApiKey() != null && !properties.getLlm().getApiKey().isBlank()) {
                builder.header("Authorization", "Bearer " + properties.getLlm().getApiKey());
            }

            HttpResponse<String> response = httpClient.send(builder.build(), HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() >= 200 && response.statusCode() < 300) {
                String body = response.body();
                return extractText(body);
            }
            return "LLM request failed: HTTP " + response.statusCode();
        } catch (Exception ex) {
            return "LLM request failed: " + ex.getMessage();
        }
    }

    private String jsonEscape(String value) {
        String escaped = value.replace("\\", "\\\\").replace("\"", "\\\"");
        return "\"" + escaped + "\"";
    }

    private String extractText(String body) {
        int idx = body.indexOf("\"text\"");
        if (idx >= 0) {
            int start = body.indexOf(":", idx) + 1;
            int end = body.indexOf("\"", start + 1);
            int firstQuote = body.indexOf("\"", start);
            if (firstQuote >= 0 && end > firstQuote) {
                return body.substring(firstQuote + 1, end);
            }
        }
        idx = body.indexOf("\"generated_text\"");
        if (idx >= 0) {
            int start = body.indexOf(":", idx) + 1;
            int end = body.indexOf("\"", start + 1);
            int firstQuote = body.indexOf("\"", start);
            if (firstQuote >= 0 && end > firstQuote) {
                return body.substring(firstQuote + 1, end);
            }
        }
        return body;
    }
}

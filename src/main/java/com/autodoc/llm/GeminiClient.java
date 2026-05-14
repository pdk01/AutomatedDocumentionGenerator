package com.autodoc.llm;

import com.autodoc.config.AutodocProperties;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;

public class GeminiClient implements LlmClient {
    private final AutodocProperties properties;
    private final HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10))
            .build();
    private final ObjectMapper objectMapper = new ObjectMapper();

    public GeminiClient(AutodocProperties properties) {
        this.properties = properties;
    }

    @Override
    public String summarize(String prompt) {
        String endpoint = properties.getLlm().getEndpoint();
        if (endpoint == null || endpoint.isBlank()) {
            return "Gemini endpoint not configured. Summary omitted.";
        }
        try {
            String apiKey = properties.getLlm().getApiKey();
            if (apiKey == null || apiKey.isBlank()) {
                return "Gemini API key missing. Summary omitted.";
            }
            String url = appendApiKey(endpoint, apiKey);
            String payload = buildPayload(prompt);

            HttpRequest.Builder requestBuilder = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .timeout(Duration.ofSeconds(60))
                    .header("Content-Type", "application/json")
                    .header("User-Agent", "autodoc/0.1");

            if (apiKey != null && !apiKey.isBlank()) {
                requestBuilder.header("x-goog-api-key", apiKey);
            }

            HttpRequest request = requestBuilder
                    .POST(HttpRequest.BodyPublishers.ofString(payload, StandardCharsets.UTF_8))
                    .build();

            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() >= 200 && response.statusCode() < 300) {
                return extractText(response.body());
            }
            String body = response.body() == null ? "" : response.body();
            return "Gemini request failed: HTTP " + response.statusCode() + (body.isBlank() ? "" : (": " + body));
        } catch (Exception ex) {
            return "Gemini request failed: " + ex.getMessage();
        }
    }

    private String buildPayload(String prompt) throws Exception {
        String escaped = objectMapper.writeValueAsString(prompt);
        return """
                {
                  "contents": [
                    {
                      "role": "user",
                      "parts": [
                        { "text": %s }
                      ]
                    }
                  ]
                }
                """.formatted(escaped);
    }

    private String appendApiKey(String endpoint, String apiKey) throws Exception {
        if (apiKey == null || apiKey.isBlank()) {
            return endpoint;
        }
        if (endpoint.contains("key=")) {
            return endpoint;
        }
        if (endpoint.contains("x-goog-api-key=")) {
            return endpoint;
        }
        String encoded = URLEncoder.encode(apiKey, StandardCharsets.UTF_8);
        String sep = endpoint.contains("?") ? "&" : "?";
        return endpoint + sep + "key=" + encoded;
    }

    private String extractText(String body) throws Exception {
        JsonNode node = objectMapper.readTree(body);
        JsonNode candidates = node.get("candidates");
        if (candidates != null && candidates.isArray() && candidates.size() > 0) {
            JsonNode parts = candidates.get(0).path("content").path("parts");
            if (parts.isArray() && parts.size() > 0) {
                JsonNode text = parts.get(0).get("text");
                if (text != null) {
                    return text.asText();
                }
            }
        }
        return body;
    }
}

package com.autodoc.service;

import org.springframework.stereotype.Service;

import java.util.regex.Pattern;

@Service
public class SecurityService {
    private static final Pattern AWS_ACCESS_KEY = Pattern.compile("AKIA[0-9A-Z]{16}");
    private static final Pattern GENERIC_SECRET = Pattern.compile("(?i)(password|secret|apikey|api_key|token)\\s*[:=]\\s*['\\\"]?[^'\\\"\\s]+");

    public String redactSecrets(String input) {
        if (input == null || input.isBlank()) {
            return input;
        }
        String redacted = AWS_ACCESS_KEY.matcher(input).replaceAll("[REDACTED_AWS_KEY]");
        redacted = GENERIC_SECRET.matcher(redacted).replaceAll("$1=[REDACTED]");
        return redacted;
    }
}

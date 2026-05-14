package com.autodoc.service;

import com.autodoc.llm.LlmClient;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;

@Service
public class LlmService {
    private final LlmClient llmClient;

    public LlmService(LlmClient llmClient) {
        this.llmClient = llmClient;
    }

    @Cacheable(value = "llmSummaries", key = "#prompt")
    public String summarizeProject(String prompt) {
        return llmClient.summarize(prompt);
    }
}

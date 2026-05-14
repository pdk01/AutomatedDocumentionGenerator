package com.autodoc.llm;

public class NoOpClient implements LlmClient {
    @Override
    public String summarize(String prompt) {
        return "LLM disabled. Summary omitted.";
    }
}

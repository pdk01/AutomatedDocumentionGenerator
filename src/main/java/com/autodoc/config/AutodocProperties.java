package com.autodoc.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "autodoc")
public class AutodocProperties {
    private String workdir;
    private int maxRepoSizeMb;
    private int maxFiles;
    private Chunk chunk = new Chunk();
    private Llm llm = new Llm();
    private Output output = new Output();
    private Email email = new Email();

    public String getWorkdir() {
        return workdir;
    }

    public void setWorkdir(String workdir) {
        this.workdir = workdir;
    }

    public int getMaxRepoSizeMb() {
        return maxRepoSizeMb;
    }

    public void setMaxRepoSizeMb(int maxRepoSizeMb) {
        this.maxRepoSizeMb = maxRepoSizeMb;
    }

    public int getMaxFiles() {
        return maxFiles;
    }

    public void setMaxFiles(int maxFiles) {
        this.maxFiles = maxFiles;
    }

    public Chunk getChunk() {
        return chunk;
    }

    public void setChunk(Chunk chunk) {
        this.chunk = chunk;
    }

    public Llm getLlm() {
        return llm;
    }

    public void setLlm(Llm llm) {
        this.llm = llm;
    }

    public Output getOutput() {
        return output;
    }

    public void setOutput(Output output) {
        this.output = output;
    }

    public Email getEmail() {
        return email;
    }

    public void setEmail(Email email) {
        this.email = email;
    }

    public static class Chunk {
        private int maxTokens;
        private int overlapTokens;

        public int getMaxTokens() {
            return maxTokens;
        }

        public void setMaxTokens(int maxTokens) {
            this.maxTokens = maxTokens;
        }

        public int getOverlapTokens() {
            return overlapTokens;
        }

        public void setOverlapTokens(int overlapTokens) {
            this.overlapTokens = overlapTokens;
        }
    }

    public static class Llm {
        private String endpoint;
        private String apiKey;
        private String model;
        private String provider;
        private int maxTokens;
        private double temperature;

        public String getEndpoint() {
            return endpoint;
        }

        public void setEndpoint(String endpoint) {
            this.endpoint = endpoint;
        }

        public String getApiKey() {
            return apiKey;
        }

        public void setApiKey(String apiKey) {
            this.apiKey = apiKey;
        }

        public String getModel() {
            return model;
        }

        public void setModel(String model) {
            this.model = model;
        }

        public String getProvider() {
            return provider;
        }

        public void setProvider(String provider) {
            this.provider = provider;
        }

        public int getMaxTokens() {
            return maxTokens;
        }

        public void setMaxTokens(int maxTokens) {
            this.maxTokens = maxTokens;
        }

        public double getTemperature() {
            return temperature;
        }

        public void setTemperature(double temperature) {
            this.temperature = temperature;
        }
    }

    public static class Output {
        private boolean includeMermaid;
        private boolean includePlantUml;

        public boolean isIncludeMermaid() {
            return includeMermaid;
        }

        public void setIncludeMermaid(boolean includeMermaid) {
            this.includeMermaid = includeMermaid;
        }

        public boolean isIncludePlantUml() {
            return includePlantUml;
        }

        public void setIncludePlantUml(boolean includePlantUml) {
            this.includePlantUml = includePlantUml;
        }
    }

    public static class Email {
        private boolean enabled;
        private String from;

        public boolean isEnabled() {
            return enabled;
        }

        public void setEnabled(boolean enabled) {
            this.enabled = enabled;
        }

        public String getFrom() {
            return from;
        }

        public void setFrom(String from) {
            this.from = from;
        }
    }
}

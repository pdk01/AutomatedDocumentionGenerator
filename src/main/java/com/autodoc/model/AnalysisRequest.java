package com.autodoc.model;

import java.nio.file.Path;

public class AnalysisRequest {
    private final String projectName;
    private final String githubUrl;
    private final Path uploadedArchive;
    private final boolean includeLlm;
    private final boolean includeDiagrams;
    private final String email;

    public AnalysisRequest(String projectName,
                           String githubUrl,
                           Path uploadedArchive,
                           boolean includeLlm,
                           boolean includeDiagrams,
                           String email) {
        this.projectName = projectName;
        this.githubUrl = githubUrl;
        this.uploadedArchive = uploadedArchive;
        this.includeLlm = includeLlm;
        this.includeDiagrams = includeDiagrams;
        this.email = email;
    }

    public String getProjectName() {
        return projectName;
    }

    public String getGithubUrl() {
        return githubUrl;
    }

    public Path getUploadedArchive() {
        return uploadedArchive;
    }

    public boolean isIncludeLlm() {
        return includeLlm;
    }

    public boolean isIncludeDiagrams() {
        return includeDiagrams;
    }

    public String getEmail() {
        return email;
    }
}

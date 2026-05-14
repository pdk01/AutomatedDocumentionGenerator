package com.autodoc.model;

import java.time.Instant;

public class JobInfo {
    private final String id;
    private JobStatus status;
    private String message;
    private Instant createdAt;
    private Instant completedAt;
    private AnalysisResult result;

    public JobInfo(String id) {
        this.id = id;
        this.status = JobStatus.QUEUED;
        this.createdAt = Instant.now();
    }

    public String getId() {
        return id;
    }

    public JobStatus getStatus() {
        return status;
    }

    public void setStatus(JobStatus status) {
        this.status = status;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getCompletedAt() {
        return completedAt;
    }

    public void setCompletedAt(Instant completedAt) {
        this.completedAt = completedAt;
    }

    public AnalysisResult getResult() {
        return result;
    }

    public void setResult(AnalysisResult result) {
        this.result = result;
    }
}

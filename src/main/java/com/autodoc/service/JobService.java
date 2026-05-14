package com.autodoc.service;

import com.autodoc.model.JobInfo;
import com.autodoc.model.JobStatus;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class JobService {
    private final Map<String, JobInfo> jobs = new ConcurrentHashMap<>();

    public JobInfo createJob() {
        String id = UUID.randomUUID().toString();
        JobInfo job = new JobInfo(id);
        jobs.put(id, job);
        return job;
    }

    public JobInfo getJob(String id) {
        return jobs.get(id);
    }

    public void markRunning(String id, String message) {
        JobInfo job = jobs.get(id);
        if (job != null) {
            job.setStatus(JobStatus.RUNNING);
            job.setMessage(message);
        }
    }

    public void markFailed(String id, String message) {
        JobInfo job = jobs.get(id);
        if (job != null) {
            job.setStatus(JobStatus.FAILED);
            job.setMessage(message);
            job.setCompletedAt(Instant.now());
        }
    }

    public void markCompleted(String id, String message) {
        JobInfo job = jobs.get(id);
        if (job != null) {
            job.setStatus(JobStatus.COMPLETED);
            job.setMessage(message);
            job.setCompletedAt(Instant.now());
        }
    }
}

package com.autodoc.controller;

import com.autodoc.model.JobInfo;
import com.autodoc.service.AnalysisService;
import com.autodoc.service.EmailService;
import com.autodoc.service.JobService;
import com.autodoc.service.ZipService;
import jakarta.validation.constraints.Email;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.Optional;

@RestController
@RequestMapping("/api/docs")
public class DocumentationController {
    private final JobService jobService;
    private final AnalysisService analysisService;
    private final ZipService zipService;
    private final EmailService emailService;

    public DocumentationController(JobService jobService, AnalysisService analysisService, ZipService zipService, EmailService emailService) {
        this.jobService = jobService;
        this.analysisService = analysisService;
        this.zipService = zipService;
        this.emailService = emailService;
    }

    @PostMapping(value = "/analyze", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<JobInfo> analyze(
            @RequestParam(required = false) String githubUrl,
            @RequestParam(required = false) String projectName,
            @RequestParam(defaultValue = "true") boolean includeLlm,
            @RequestParam(defaultValue = "true") boolean includeDiagrams,
            @RequestParam(required = false) @Email String email,
            @RequestPart(required = false) MultipartFile archive
    ) throws IOException {
        if (!StringUtils.hasText(githubUrl) && (archive == null || archive.isEmpty())) {
            return ResponseEntity.badRequest().build();
        }

        Path uploaded = null;
        if (archive != null && !archive.isEmpty()) {
            Path temp = Files.createTempFile("autodoc-upload-", ".zip");
            archive.transferTo(temp);
            uploaded = temp;
        }

        String resolvedProjectName = StringUtils.hasText(projectName)
                ? projectName
                : Optional.ofNullable(githubUrl)
                .map(url -> url.substring(url.lastIndexOf('/') + 1))
                .orElse("uploaded-project");

        JobInfo job = jobService.createJob();
        analysisService.runAnalysis(job.getId(), resolvedProjectName, githubUrl, uploaded, includeLlm, includeDiagrams, email);
        return ResponseEntity.accepted().body(job);
    }

    @GetMapping("/jobs/{id}")
    public ResponseEntity<JobInfo> getJob(@PathVariable String id) {
        JobInfo job = jobService.getJob(id);
        if (job == null) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(job);
    }

    @GetMapping("/jobs/{id}/download")
    public ResponseEntity<ByteArrayResource> download(@PathVariable String id) throws IOException {
        JobInfo job = jobService.getJob(id);
        if (job == null || job.getResult() == null) {
            return ResponseEntity.notFound().build();
        }
        byte[] zipBytes = zipService.createZip(job.getResult());
        ByteArrayResource resource = new ByteArrayResource(zipBytes);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"autodoc-" + id + ".zip\"")
                .contentType(MediaType.APPLICATION_OCTET_STREAM)
                .contentLength(zipBytes.length)
                .body(resource);
    }

    @PostMapping("/test-email")
    public ResponseEntity<Map<String, String>> testEmail(@RequestParam @Email String email) {
        try {
            emailService.sendTestEmail(email);
            return ResponseEntity.ok(Map.of("status", "sent"));
        } catch (Exception ex) {
            return ResponseEntity.internalServerError().body(Map.of("status", "failed", "error", ex.getMessage()));
        }
    }
}

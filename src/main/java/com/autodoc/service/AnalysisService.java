package com.autodoc.service;

import com.autodoc.model.AnalysisRequest;
import com.autodoc.model.AnalysisResult;
import com.autodoc.model.DiagramBundle;
import com.autodoc.model.JobInfo;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.nio.file.Path;
import java.time.Instant;
import java.util.Map;

@Service
public class AnalysisService {
    private final JobService jobService;
    private final RepoService repoService;
    private final ParserService parserService;
    private final DiagramService diagramService;
    private final DocumentService documentService;
    private final EmailService emailService;
    private final EvaluationService evaluationService;
    private final DocumentationService documentationService;

    public AnalysisService(JobService jobService,
                           RepoService repoService,
                           ParserService parserService,
                           DiagramService diagramService,
                           DocumentService documentService,
                           EmailService emailService,
                           EvaluationService evaluationService,
                           DocumentationService documentationService) {
        this.jobService = jobService;
        this.repoService = repoService;
        this.parserService = parserService;
        this.diagramService = diagramService;
        this.documentService = documentService;
        this.emailService = emailService;
        this.evaluationService = evaluationService;
        this.documentationService = documentationService;
    }

    @Async
    public void runAnalysis(String jobId,
                            String projectName,
                            String githubUrl,
                            Path uploadedArchive,
                            boolean includeLlm,
                            boolean includeDiagrams,
                            String email) {
        jobService.markRunning(jobId, "Starting analysis");
        Path workingDir = null;
        try {
            AnalysisRequest request = new AnalysisRequest(projectName, githubUrl, uploadedArchive, includeLlm, includeDiagrams, email);
            workingDir = repoService.prepareRepository(request);
            ParserService.ParsedProject parsedProject = parserService.parseProject(workingDir);

            AnalysisResult result = new AnalysisResult();
            result.setProjectName(projectName);
            result.setEndpoints(parsedProject.getEndpoints());
            result.setMethods(parsedProject.getMethods());
            result.setExternalCalls(parsedProject.getExternalCalls());
            result.setMethodCalls(parsedProject.getMethodCalls());
            Map<String, Object> eval = evaluationService.evaluate(parsedProject, workingDir);
            DocumentationService.DocumentationBundle bundle = documentationService.generateBundle(parsedProject, null);
            result.setMetrics(Map.of(
                    "filesScanned", parsedProject.getFilesScanned(),
                    "endpointsFound", parsedProject.getEndpoints().size(),
                    "methodsFound", parsedProject.getMethods().size(),
                    "externalCallsFound", parsedProject.getExternalCalls().size(),
                    "methodCallsFound", parsedProject.getMethodCalls().size(),
                    "generatedAt", Instant.now().toString(),
                    "evaluation", eval
            ));
            result.setDocumentationIndexMarkdown(bundle.indexMarkdown());
            result.setControllerDocs(bundle.controllerDocs());

            if (includeDiagrams) {
                DiagramBundle diagrams = diagramService.generateDiagrams(parsedProject);
                result.setDiagrams(diagrams);
            }

            String summary = documentService.generateMarkdownSummary(parsedProject, includeLlm);
            result.setSummaryMarkdown(summary);

            JobInfo job = jobService.getJob(jobId);
            if (job != null) {
                job.setResult(result);
            }
            jobService.markCompleted(jobId, "Analysis complete");

            if (email != null && !email.isBlank()) {
                emailService.sendResult(email, result);
            }
        } catch (Exception ex) {
            jobService.markFailed(jobId, "Analysis failed: " + ex.getMessage());
        } finally {
            if (workingDir != null) {
                repoService.cleanup(workingDir);
            }
            if (uploadedArchive != null) {
                repoService.cleanup(uploadedArchive);
            }
        }
    }
}

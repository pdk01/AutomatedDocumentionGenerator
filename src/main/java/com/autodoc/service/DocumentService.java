package com.autodoc.service;

import com.autodoc.model.EndpointInfo;
import com.autodoc.model.ExternalCall;
import com.autodoc.model.MethodDoc;
import com.autodoc.model.MethodCallEdge;
import org.springframework.stereotype.Service;

import java.util.Comparator;
import java.util.stream.Collectors;

@Service
public class DocumentService {
    private final LlmService llmService;
    private final SecurityService securityService;

    public DocumentService(LlmService llmService, SecurityService securityService) {
        this.llmService = llmService;
        this.securityService = securityService;
    }

    public String generateMarkdownSummary(ParserService.ParsedProject project, boolean includeLlm) {
        StringBuilder sb = new StringBuilder();
        sb.append("# Automated Documentation\n\n");
        sb.append("## REST Endpoints\n\n");
        sb.append("| Method | Path | Controller | Method |\n");
        sb.append("| --- | --- | --- | --- |\n");

        for (EndpointInfo endpoint : project.getEndpoints().stream()
                .sorted(Comparator.comparing(EndpointInfo::getPath))
                .collect(Collectors.toList())) {
            sb.append("| ").append(endpoint.getHttpMethod())
                    .append(" | ").append(endpoint.getPath())
                    .append(" | ").append(endpoint.getController())
                    .append(" | ").append(endpoint.getMethod())
                    .append(" |\n");
        }

        sb.append("\n## Method Summaries\n\n");
        for (MethodDoc method : project.getMethods()) {
            sb.append("- `").append(method.getClassName()).append(".").append(method.getMethodName()).append("`: ");
            String desc = method.getDescription();
            if (desc == null || desc.isBlank()) {
                desc = "No Javadoc provided.";
            }
            sb.append(desc).append("\n");
        }

        sb.append("\n## External Calls\n\n");
        if (project.getExternalCalls().isEmpty()) {
            sb.append("No external calls detected.\n");
        } else {
            for (ExternalCall call : project.getExternalCalls()) {
                sb.append("- ").append(call.getType())
                        .append(" via ").append(call.getTarget())
                        .append(" from ").append(call.getSourceMethod())
                        .append("\n");
            }
        }

        sb.append("\n## Method Call Graph (Static)\n\n");
        if (project.getMethodCalls() == null || project.getMethodCalls().isEmpty()) {
            sb.append("No method call edges detected.\n");
        } else {
            for (MethodCallEdge edge : project.getMethodCalls().stream().limit(200).collect(Collectors.toList())) {
                sb.append("- ").append(edge.getFrom()).append(" -> ").append(edge.getTo()).append("\n");
            }
            if (project.getMethodCalls().size() > 200) {
                sb.append("- ... ").append(project.getMethodCalls().size() - 200).append(" more\n");
            }
        }

        if (includeLlm) {
            String prompt = buildPrompt(project);
            String safePrompt = securityService.redactSecrets(prompt);
            String llmSummary = llmService.summarizeProject(safePrompt);
            sb.append("\n## LLM Summary\n\n");
            sb.append(llmSummary).append("\n");
        }

        if (project.getEdges() != null && !project.getEdges().isEmpty()) {
            sb.append("\n## Service Flow (Mermaid)\n\n");
            sb.append("```mermaid\n");
            sb.append("flowchart LR\n");
            for (ParserService.Edge edge : project.getEdges()) {
                if (!edge.getFrom().equals(edge.getTo())) {
                    sb.append("  ").append(edge.getFrom()).append(" --> ").append(edge.getTo()).append("\n");
                }
            }
            sb.append("```\n");
        }

        return sb.toString();
    }

    private String buildPrompt(ParserService.ParsedProject project) {
        String endpoints = project.getEndpoints().stream()
                .map(e -> e.getHttpMethod() + " " + e.getPath() + " -> " + e.getController() + "." + e.getMethod())
                .collect(Collectors.joining("\n"));
        String methods = project.getMethods().stream()
                .map(m -> m.getClassName() + "." + m.getMethodName() + " " + m.getSignature())
                .limit(200)
                .collect(Collectors.joining("\n"));

        return """
                You are generating concise documentation for a Spring Boot microservice.
                Provide a project overview, key responsibilities, and any notable integrations.

                Endpoints:
                %s

                Methods:
                %s
                """.formatted(endpoints, methods);
    }
}

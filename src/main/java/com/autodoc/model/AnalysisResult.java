package com.autodoc.model;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class AnalysisResult {
    private String projectName;
    private List<EndpointInfo> endpoints = new ArrayList<>();
    private List<MethodDoc> methods = new ArrayList<>();
    private List<ExternalCall> externalCalls = new ArrayList<>();
    private List<MethodCallEdge> methodCalls = new ArrayList<>();
    private DiagramBundle diagrams;
    private Map<String, Object> metrics;
    private String summaryMarkdown;
    private String documentationIndexMarkdown;
    private Map<String, String> controllerDocs;

    public String getProjectName() {
        return projectName;
    }

    public void setProjectName(String projectName) {
        this.projectName = projectName;
    }

    public List<EndpointInfo> getEndpoints() {
        return endpoints;
    }

    public void setEndpoints(List<EndpointInfo> endpoints) {
        this.endpoints = endpoints;
    }

    public List<MethodDoc> getMethods() {
        return methods;
    }

    public void setMethods(List<MethodDoc> methods) {
        this.methods = methods;
    }

    public List<ExternalCall> getExternalCalls() {
        return externalCalls;
    }

    public void setExternalCalls(List<ExternalCall> externalCalls) {
        this.externalCalls = externalCalls;
    }

    public List<MethodCallEdge> getMethodCalls() {
        return methodCalls;
    }

    public void setMethodCalls(List<MethodCallEdge> methodCalls) {
        this.methodCalls = methodCalls;
    }

    public DiagramBundle getDiagrams() {
        return diagrams;
    }

    public void setDiagrams(DiagramBundle diagrams) {
        this.diagrams = diagrams;
    }

    public Map<String, Object> getMetrics() {
        return metrics;
    }

    public void setMetrics(Map<String, Object> metrics) {
        this.metrics = metrics;
    }

    public String getSummaryMarkdown() {
        return summaryMarkdown;
    }

    public void setSummaryMarkdown(String summaryMarkdown) {
        this.summaryMarkdown = summaryMarkdown;
    }

    public String getDocumentationIndexMarkdown() {
        return documentationIndexMarkdown;
    }

    public void setDocumentationIndexMarkdown(String documentationIndexMarkdown) {
        this.documentationIndexMarkdown = documentationIndexMarkdown;
    }

    public Map<String, String> getControllerDocs() {
        return controllerDocs;
    }

    public void setControllerDocs(Map<String, String> controllerDocs) {
        this.controllerDocs = controllerDocs;
    }
}

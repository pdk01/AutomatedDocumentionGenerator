package com.autodoc.service;

import com.autodoc.config.AutodocProperties;
import com.autodoc.model.DiagramBundle;
import org.springframework.stereotype.Service;

import java.util.HashSet;
import java.util.Map;
import java.util.Set;

@Service
public class DiagramService {
    private final AutodocProperties properties;

    public DiagramService(AutodocProperties properties) {
        this.properties = properties;
    }

    public DiagramBundle generateDiagrams(ParserService.ParsedProject project) {
        String mermaid = null;
        String plantUml = null;

        if (properties.getOutput().isIncludeMermaid()) {
            mermaid = buildMermaid(project);
        }
        if (properties.getOutput().isIncludePlantUml()) {
            plantUml = buildPlantUml(project);
        }

        return new DiagramBundle(mermaid, plantUml);
    }

    private String buildMermaid(ParserService.ParsedProject project) {
        StringBuilder sb = new StringBuilder();
        sb.append("flowchart LR\n");
        Map<String, String> roles = project.getClassRoles();
        Set<String> nodes = new HashSet<>();

        for (ParserService.Edge edge : project.getEdges()) {
            String from = edge.getFrom();
            String to = edge.getTo();
            if (from.equals(to)) {
                continue;
            }
            nodes.add(from);
            nodes.add(to);
            sb.append("  ").append(from).append(" --> ").append(to).append("\n");
        }

        for (String node : nodes) {
            String role = roles.get(node);
            if (role != null) {
                String style = switch (role) {
                    case "controller" -> ":::controller";
                    case "service" -> ":::service";
                    case "repository" -> ":::repo";
                    default -> "";
                };
                if (!style.isEmpty()) {
                    sb.append("  ").append(node).append(style).append("\n");
                }
            }
        }

        sb.append("  classDef controller fill:#E3F2FD,stroke:#1E88E5,color:#0D47A1\n");
        sb.append("  classDef service fill:#F1F8E9,stroke:#7CB342,color:#33691E\n");
        sb.append("  classDef repo fill:#FFF3E0,stroke:#FB8C00,color:#E65100\n");

        return sb.toString();
    }

    private String buildPlantUml(ParserService.ParsedProject project) {
        StringBuilder sb = new StringBuilder();
        sb.append("@startuml\n");
        sb.append("skinparam packageStyle rectangle\n");
        for (ParserService.Edge edge : project.getEdges()) {
            if (!edge.getFrom().equals(edge.getTo())) {
                sb.append(edge.getFrom()).append(" --> ").append(edge.getTo()).append("\n");
            }
        }
        sb.append("@enduml\n");
        return sb.toString();
    }
}

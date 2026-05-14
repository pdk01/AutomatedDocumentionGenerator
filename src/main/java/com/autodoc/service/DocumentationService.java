package com.autodoc.service;

import com.autodoc.model.EndpointInfo;
import com.autodoc.model.MethodCallEdge;
import com.autodoc.model.MethodDoc;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.nio.file.Path;
import java.time.Instant;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class DocumentationService {
    public DocumentationBundle generateBundle(ParserService.ParsedProject project, String commit) {
        Map<String, List<EndpointInfo>> byController = project.getEndpoints().stream()
                .collect(Collectors.groupingBy(EndpointInfo::getController));

        Map<String, String> docs = new LinkedHashMap<>();
        List<IndexEntry> index = new ArrayList<>();

        for (Map.Entry<String, List<EndpointInfo>> entry : byController.entrySet()) {
            String controller = entry.getKey();
            List<EndpointInfo> endpoints = entry.getValue();
            String doc = buildControllerDoc(project, controller, endpoints);
            String fileName = "Controller_" + controller + ".md";
            docs.put(fileName, doc);
            String description = summarizeController(project, controller, endpoints);
            index.add(new IndexEntry(fileName, description));
        }

        index.sort(Comparator.comparing(IndexEntry::fileName));
        String indexMarkdown = buildIndex(index, commit);
        return new DocumentationBundle(indexMarkdown, docs);
    }

    private String buildControllerDoc(ParserService.ParsedProject project, String controller, List<EndpointInfo> endpoints) {
        StringBuilder sb = new StringBuilder();
        sb.append(controller).append("\n\n");

        String controllerDoc = findControllerDoc(project, controller);
        if (StringUtils.hasText(controllerDoc)) {
            sb.append(controllerDoc).append("\n\n");
        } else {
            sb.append("Controller that exposes HTTP endpoints and orchestrates downstream services.\n\n");
        }

        List<String> primaryServices = endpoints.stream()
                .flatMap(ep -> primaryServiceMethods(project, ep).stream())
                .distinct()
                .collect(Collectors.toList());
        if (!primaryServices.isEmpty()) {
            sb.append("Primary Dependencies:\n");
            for (String svc : primaryServices) {
                sb.append("- ").append(svc).append("\n");
            }
            sb.append("\n");
        }

        sb.append("| HTTP | Path | Consumes | Produces | Auth/Security | Validation | Primary Service Method(s) | Key Exceptions |\n");
        sb.append("| --- | --- | --- | --- | --- | --- | --- | --- |\n");

        for (EndpointInfo ep : endpoints.stream()
                .sorted(Comparator.comparing(EndpointInfo::getPath).thenComparing(EndpointInfo::getMethod))
                .collect(Collectors.toList())) {
            String primary = String.join("<br>", primaryServiceMethods(project, ep));
            sb.append("| ").append(nullToDash(ep.getHttpMethod()))
                    .append(" | ").append(nullToDash(ep.getPath()))
                    .append(" | ").append(nullToDash(ep.getConsumes()))
                    .append(" | ").append(nullToDash(ep.getProduces()))
                    .append(" | ").append(nullToDash(ep.getAuth()))
                    .append(" | ").append(nullToDash(ep.getValidation()))
                    .append(" | ").append(primary.isBlank() ? "-" : primary)
                    .append(" | ").append(nullToDash(ep.getKeyExceptions()))
                    .append(" |\n");
        }

        sb.append("\nEnd-to-End Lifecycles\n\n");
        for (EndpointInfo ep : endpoints) {
            sb.append("##### ").append(ep.getHttpMethod()).append(" ")
                    .append(ep.getPath()).append(" — ")
                    .append(ep.getController()).append(".").append(ep.getMethod())
                    .append("(").append(ep.getMethodSignature()).append(")")
                    .append("\n");

            String quick = StringUtils.hasText(ep.getDescription())
                    ? ep.getDescription()
                    : "Processes the request and delegates to downstream services.";
            sb.append("Quick Narrative: ").append(quick).append("\n\n");

            List<String> steps = buildLifecycleSteps(project, ep);
            if (steps.isEmpty()) {
                sb.append("Lifecycle Steps:\n");
                sb.append("1. No deeper call graph edges detected for this endpoint.\n\n");
            } else {
                sb.append("Lifecycle Steps:\n");
                int idx = 1;
                for (String step : steps) {
                    sb.append(idx++).append(". ").append(step).append("\n");
                }
                sb.append("\n");
            }

            String mermaid = buildMermaidFlow(project, ep);
            if (StringUtils.hasText(mermaid)) {
                sb.append("```mermaid\n").append(mermaid).append("```\n\n");
            }

            String roleFlow = buildRoleFlow(project, ep);
            if (StringUtils.hasText(roleFlow)) {
                sb.append("```mermaid\n").append(roleFlow).append("```\n\n");
            }

            List<String> tests = findRelatedTests(project, ep.getController());
            if (!tests.isEmpty()) {
                sb.append("Related Tests\n");
                for (String test : tests) {
                    sb.append("- `").append(test).append("`\n");
                }
                sb.append("\n");
            }
        }

        List<String> external = externalCallsForControllers(project, endpoints);
        if (!external.isEmpty()) {
            sb.append("External Calls\n");
            for (String call : external) {
                sb.append("- ").append(call).append("\n");
            }
            sb.append("\n");
        }

        Set<String> reachableClasses = reachableClasses(project, endpoints);
        Map<String, List<MethodDoc>> serviceDocs = summarizeByRole(project, "service", reachableClasses);
        if (!serviceDocs.isEmpty()) {
            sb.append("Service Summaries\n");
            appendRoleSummaries(sb, serviceDocs);
            sb.append("\n");
        }

        Map<String, List<MethodDoc>> repoDocs = summarizeByRole(project, "repository", reachableClasses);
        if (!repoDocs.isEmpty()) {
            sb.append("Repository Summaries\n");
            appendRoleSummaries(sb, repoDocs);
            sb.append("\n");
        }

        return sb.toString();
    }

    private String buildIndex(List<IndexEntry> entries, String commit) {
        StringBuilder sb = new StringBuilder();
        sb.append("Documentation Index\n\n");
        sb.append("- Generated at: ").append(Instant.now()).append("\n");
        if (StringUtils.hasText(commit)) {
            sb.append("- Commit: ").append(commit).append("\n");
        }
        sb.append("\n| File | Description |\n| --- | --- |\n");
        for (IndexEntry entry : entries) {
            sb.append("| [").append(entry.fileName()).append("](").append(entry.fileName()).append(") | ")
                    .append(entry.description()).append(" |\n");
        }
        return sb.toString();
    }

    private String summarizeController(ParserService.ParsedProject project, String controller, List<EndpointInfo> endpoints) {
        String doc = findControllerDoc(project, controller);
        if (StringUtils.hasText(doc)) {
            return doc.length() > 120 ? doc.substring(0, 120) + "..." : doc;
        }
        if (!endpoints.isEmpty()) {
            return "Endpoints: " + endpoints.stream()
                    .map(e -> e.getHttpMethod() + " " + e.getPath())
                    .limit(3)
                    .collect(Collectors.joining(", "));
        }
        return "Controller documentation.";
    }

    private String findControllerDoc(ParserService.ParsedProject project, String controller) {
        String fqn = project.getSimpleToFqn().get(controller);
        if (fqn == null) {
            return null;
        }
        return project.getClassDocs().get(fqn);
    }

    private List<String> primaryServiceMethods(ParserService.ParsedProject project, EndpointInfo ep) {
        String source = ep.getControllerFqn() + "#" + ep.getMethod();
        Map<String, String> roles = project.getClassRolesFqn();
        List<String> services = new ArrayList<>();
        for (MethodCallEdge edge : project.getMethodCalls()) {
            if (!source.equals(edge.getFrom())) {
                continue;
            }
            String targetClass = edge.getTo().split("#", 2)[0];
            String role = roles.get(targetClass);
            if ("service".equals(role) || "repository".equals(role)) {
                services.add(edge.getTo().replace("#", "."));
            }
        }
        return services.stream().distinct().limit(6).collect(Collectors.toList());
    }

    private List<String> buildLifecycleSteps(ParserService.ParsedProject project, EndpointInfo ep) {
        List<String> steps = new ArrayList<>();
        String root = ep.getControllerFqn() + "#" + ep.getMethod();
        Map<String, List<MethodCallEdge>> outgoing = project.getMethodCalls().stream()
                .collect(Collectors.groupingBy(MethodCallEdge::getFrom));

        Set<String> visited = new HashSet<>();
        Deque<String> queue = new ArrayDeque<>();
        queue.add(root);
        visited.add(root);

        int depth = 0;
        while (!queue.isEmpty() && depth < 3 && steps.size() < 12) {
            int size = queue.size();
            for (int i = 0; i < size; i++) {
                String current = queue.poll();
                List<MethodCallEdge> edges = outgoing.getOrDefault(current, List.of());
                for (MethodCallEdge edge : edges) {
                    String target = edge.getTo();
                    if (visited.add(target)) {
                        steps.add("Calls `" + target.replace("#", ".") + "`.");
                        queue.add(target);
                    }
                    if (steps.size() >= 12) {
                        break;
                    }
                }
                if (steps.size() >= 12) {
                    break;
                }
            }
            depth++;
        }
        return steps;
    }

    private String buildMermaidFlow(ParserService.ParsedProject project, EndpointInfo ep) {
        String root = ep.getControllerFqn() + "#" + ep.getMethod();
        Map<String, List<MethodCallEdge>> outgoing = project.getMethodCalls().stream()
                .collect(Collectors.groupingBy(MethodCallEdge::getFrom));

        Set<String> nodes = new LinkedHashSet<>();
        List<String> edges = new ArrayList<>();
        nodes.add(root);

        Deque<String> queue = new ArrayDeque<>();
        queue.add(root);
        int depth = 0;
        Set<String> visited = new HashSet<>();
        visited.add(root);

        while (!queue.isEmpty() && depth < 3) {
            int size = queue.size();
            for (int i = 0; i < size; i++) {
                String current = queue.poll();
                for (MethodCallEdge edge : outgoing.getOrDefault(current, List.of())) {
                    String target = edge.getTo();
                    nodes.add(target);
                    edges.add("  " + sanitize(current) + " --> " + sanitize(target));
                    if (visited.add(target)) {
                        queue.add(target);
                    }
                }
            }
            depth++;
        }

        if (edges.isEmpty()) {
            return null;
        }

        StringBuilder sb = new StringBuilder();
        sb.append("flowchart LR\n");
        for (String edge : edges) {
            sb.append(edge).append("\n");
        }
        for (String node : nodes) {
            sb.append("  ").append(sanitize(node))
                    .append("[\"").append(node.replace("#", ".")).append("\"]\n");
        }
        return sb.toString();
    }

    private String buildRoleFlow(ParserService.ParsedProject project, EndpointInfo ep) {
        String root = ep.getControllerFqn() + "#" + ep.getMethod();
        Map<String, List<MethodCallEdge>> outgoing = project.getMethodCalls().stream()
                .collect(Collectors.groupingBy(MethodCallEdge::getFrom));

        Map<String, String> roles = project.getClassRolesFqn();
        Set<String> classEdges = new LinkedHashSet<>();
        Set<String> nodes = new LinkedHashSet<>();

        Deque<String> queue = new ArrayDeque<>();
        Set<String> visited = new HashSet<>();
        queue.add(root);
        visited.add(root);

        int depth = 0;
        while (!queue.isEmpty() && depth < 4) {
            int size = queue.size();
            for (int i = 0; i < size; i++) {
                String current = queue.poll();
                for (MethodCallEdge edge : outgoing.getOrDefault(current, List.of())) {
                    String fromClass = current.split("#", 2)[0];
                    String toClass = edge.getTo().split("#", 2)[0];
                    nodes.add(fromClass);
                    nodes.add(toClass);
                    classEdges.add(sanitize(fromClass) + " --> " + sanitize(toClass));
                    if (visited.add(edge.getTo())) {
                        queue.add(edge.getTo());
                    }
                }
            }
            depth++;
        }

        if (classEdges.isEmpty()) {
            return null;
        }

        StringBuilder sb = new StringBuilder();
        sb.append("flowchart LR\n");
        for (String edge : classEdges) {
            sb.append("  ").append(edge).append("\n");
        }
        for (String node : nodes) {
            String role = roles.get(node);
            String style = switch (role == null ? "" : role) {
                case "controller" -> ":::controller";
                case "service" -> ":::service";
                case "repository" -> ":::repo";
                default -> "";
            };
            sb.append("  ").append(sanitize(node))
                    .append("[\"").append(node).append("\"]")
                    .append(style)
                    .append("\n");
        }
        sb.append("  classDef controller fill:#E3F2FD,stroke:#1E88E5,color:#0D47A1\n");
        sb.append("  classDef service fill:#F1F8E9,stroke:#7CB342,color:#33691E\n");
        sb.append("  classDef repo fill:#FFF3E0,stroke:#FB8C00,color:#E65100\n");
        return sb.toString();
    }

    private Map<String, List<MethodDoc>> summarizeByRole(ParserService.ParsedProject project, String role, Set<String> allowedFqn) {
        Map<String, String> roles = project.getClassRolesFqn();
        Map<String, List<MethodDoc>> grouped = new LinkedHashMap<>();
        for (MethodDoc method : project.getMethods()) {
            String fqn = project.getSimpleToFqn().get(method.getClassName());
            if (fqn == null) {
                continue;
            }
            if (allowedFqn != null && !allowedFqn.isEmpty() && !allowedFqn.contains(fqn)) {
                continue;
            }
            String r = roles.get(fqn);
            if (!role.equals(r)) {
                continue;
            }
            grouped.computeIfAbsent(method.getClassName(), k -> new ArrayList<>()).add(method);
        }
        return grouped;
    }

    private Set<String> reachableClasses(ParserService.ParsedProject project, List<EndpointInfo> endpoints) {
        Map<String, List<MethodCallEdge>> outgoing = project.getMethodCalls().stream()
                .collect(Collectors.groupingBy(MethodCallEdge::getFrom));
        Set<String> classes = new LinkedHashSet<>();
        Deque<String> queue = new ArrayDeque<>();
        Set<String> visited = new HashSet<>();

        for (EndpointInfo ep : endpoints) {
            String root = ep.getControllerFqn() + "#" + ep.getMethod();
            queue.add(root);
            visited.add(root);
        }

        int depth = 0;
        while (!queue.isEmpty() && depth < 4) {
            int size = queue.size();
            for (int i = 0; i < size; i++) {
                String current = queue.poll();
                classes.add(current.split("#", 2)[0]);
                for (MethodCallEdge edge : outgoing.getOrDefault(current, List.of())) {
                    if (visited.add(edge.getTo())) {
                        queue.add(edge.getTo());
                    }
                }
            }
            depth++;
        }
        return classes;
    }

    private void appendRoleSummaries(StringBuilder sb, Map<String, List<MethodDoc>> grouped) {
        for (Map.Entry<String, List<MethodDoc>> entry : grouped.entrySet()) {
            sb.append("- ").append(entry.getKey()).append(": ");
            List<MethodDoc> methods = entry.getValue();
            String preview = methods.stream()
                    .map(m -> m.getMethodName())
                    .distinct()
                    .limit(6)
                    .collect(Collectors.joining(", "));
            sb.append("methods: ").append(preview);
            if (methods.size() > 6) {
                sb.append(", ...");
            }
            sb.append("\n");
        }
    }

    private List<String> findRelatedTests(ParserService.ParsedProject project, String controller) {
        List<String> matches = new ArrayList<>();
        for (Path test : project.getTestFiles()) {
            try {
                String content = java.nio.file.Files.readString(test);
                if (content.contains(controller)) {
                    matches.add(test.toString());
                }
            } catch (Exception ignored) {
            }
        }
        return matches.stream().distinct().limit(5).collect(Collectors.toList());
    }

    private List<String> externalCallsForControllers(ParserService.ParsedProject project, List<EndpointInfo> endpoints) {
        Set<String> classes = reachableClasses(project, endpoints);
        List<String> calls = new ArrayList<>();
        for (com.autodoc.model.ExternalCall call : project.getExternalCalls()) {
            String sourceClass = call.getSourceMethod().split("\\.", 2)[0];
            String fqn = project.getSimpleToFqn().getOrDefault(sourceClass, sourceClass);
            if (classes.contains(fqn)) {
                calls.add(call.getType() + " via " + call.getTarget() + " from " + call.getSourceMethod());
            }
        }
        return calls.stream().distinct().limit(10).collect(Collectors.toList());
    }

    private String nullToDash(String value) {
        return StringUtils.hasText(value) ? value : "-";
    }

    private String sanitize(String value) {
        return value.replaceAll("[^A-Za-z0-9_]", "_");
    }

    public record DocumentationBundle(String indexMarkdown, Map<String, String> controllerDocs) {}
    private record IndexEntry(String fileName, String description) {}
}

package com.autodoc.service;

import com.autodoc.config.AutodocProperties;
import com.autodoc.model.EndpointInfo;
import com.autodoc.model.ExternalCall;
import com.autodoc.model.MethodCallEdge;
import com.autodoc.model.MethodDoc;
import com.github.javaparser.StaticJavaParser;
import com.github.javaparser.ast.CompilationUnit;
import com.github.javaparser.ast.body.ClassOrInterfaceDeclaration;
import com.github.javaparser.ast.body.ConstructorDeclaration;
import com.github.javaparser.ast.body.FieldDeclaration;
import com.github.javaparser.ast.body.MethodDeclaration;
import com.github.javaparser.ast.comments.JavadocComment;
import com.github.javaparser.ast.expr.*;
import com.github.javaparser.ast.nodeTypes.NodeWithAnnotations;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class ParserService {
    private final AutodocProperties properties;

    public ParserService(AutodocProperties properties) {
        this.properties = properties;
    }

    public ParsedProject parseProject(Path repoRoot) throws IOException {
        int maxFiles = properties.getMaxFiles();
        java.util.stream.Stream<Path> stream = Files.walk(repoRoot)
                .filter(p -> p.toString().endsWith(".java"));
        if (maxFiles > 0) {
            stream = stream.limit(maxFiles);
        }
        List<Path> javaFiles = stream.collect(Collectors.toList());
        List<Path> testFiles = javaFiles.stream()
                .filter(p -> p.toString().contains("src\\test") || p.toString().contains("/src/test"))
                .collect(Collectors.toList());

        List<EndpointInfo> endpoints = new ArrayList<>();
        List<MethodDoc> methods = new ArrayList<>();
        List<ExternalCall> externalCalls = new ArrayList<>();
        List<MethodCallEdge> methodCalls = new ArrayList<>();
        List<Edge> edges = new ArrayList<>();
        Map<String, String> classRoles = new HashMap<>();
        Map<String, String> classRolesFqn = new HashMap<>();
        Map<String, String> classDocs = new HashMap<>();
        Map<String, ClassInfo> classes = new HashMap<>();
        Map<String, String> simpleToFqn = new HashMap<>();

        for (Path javaFile : javaFiles) {
            CompilationUnit cu;
            try {
                cu = StaticJavaParser.parse(javaFile);
            } catch (Exception ex) {
                continue;
            }
            String pkg = cu.getPackageDeclaration()
                    .map(p -> p.getNameAsString())
                    .orElse("");
            for (ClassOrInterfaceDeclaration clazz : cu.findAll(ClassOrInterfaceDeclaration.class)) {
                String className = clazz.getNameAsString();
                String fqn = pkg.isBlank() ? className : pkg + "." + className;
                ClassInfo info = classes.computeIfAbsent(fqn, k -> new ClassInfo(fqn, className));
                simpleToFqn.putIfAbsent(className, fqn);
                info.methods.addAll(clazz.getMethods().stream()
                        .map(MethodDeclaration::getNameAsString)
                        .collect(Collectors.toSet()));
                for (FieldDeclaration field : clazz.getFields()) {
                    field.getVariables().forEach(v -> info.fields.put(v.getNameAsString(), v.getType().asString()));
                }
                for (ConstructorDeclaration ctor : clazz.getConstructors()) {
                    ctor.getParameters().forEach(p -> info.constructorTypes.add(p.getType().asString()));
                }
                clazz.getJavadocComment().ifPresent(doc -> classDocs.put(fqn, extractJavadoc(doc)));
            }
        }

        for (Path javaFile : javaFiles) {
            CompilationUnit cu;
            try {
                cu = StaticJavaParser.parse(javaFile);
            } catch (Exception ex) {
                continue;
            }
            String pkg = cu.getPackageDeclaration()
                    .map(p -> p.getNameAsString())
                    .orElse("");

            for (ClassOrInterfaceDeclaration clazz : cu.findAll(ClassOrInterfaceDeclaration.class)) {
                String className = clazz.getNameAsString();
                String fqn = pkg.isBlank() ? className : pkg + "." + className;
                String role = detectRole(clazz);
                if (role != null) {
                    classRoles.put(className, role);
                    classRolesFqn.put(fqn, role);
                }

                String basePath = extractBasePath(clazz);
                String baseConsumes = extractConsumesOrProduces(clazz, "consumes");
                String baseProduces = extractConsumesOrProduces(clazz, "produces");
                String baseAuth = extractAuth(clazz);
                String baseValidation = extractValidation(clazz, null);

                for (MethodDeclaration method : clazz.getMethods()) {
                    String signature = method.getDeclarationAsString(false, false, false);
                    String description = extractJavadoc(method.getJavadocComment().orElse(null));
                    methods.add(new MethodDoc(className, method.getNameAsString(), signature, description, repoRoot.relativize(javaFile).toString()));

                    List<EndpointInfo> methodEndpoints = extractEndpoints(className, fqn, repoRoot.relativize(javaFile).toString(),
                            basePath, baseConsumes, baseProduces, baseAuth, baseValidation, method);
                    endpoints.addAll(methodEndpoints);

                    externalCalls.addAll(findExternalCalls(method, className));
                    methodCalls.addAll(findMethodCalls(method, fqn, classes, simpleToFqn));
                }

                edges.addAll(extractDependencyEdges(clazz, className));
            }
        }

        return new ParsedProject(endpoints, methods, externalCalls, methodCalls, edges, javaFiles.size(), classRoles,
                classRolesFqn, classDocs, simpleToFqn, testFiles);
    }

    private String detectRole(ClassOrInterfaceDeclaration clazz) {
        if (hasAnnotation(clazz, "RestController") || hasAnnotation(clazz, "Controller")) {
            return "controller";
        }
        if (hasAnnotation(clazz, "Service")) {
            return "service";
        }
        if (hasAnnotation(clazz, "Repository")) {
            return "repository";
        }
        String name = clazz.getNameAsString();
        String lower = name.toLowerCase();
        if (lower.endsWith("controller")) {
            return "controller";
        }
        if (lower.endsWith("service")) {
            return "service";
        }
        if (lower.endsWith("repository") || lower.endsWith("repo") || lower.endsWith("dao")) {
            return "repository";
        }
        return null;
    }

    private String extractBasePath(ClassOrInterfaceDeclaration clazz) {
        return clazz.getAnnotationByName("RequestMapping")
                .map(this::extractPathValue)
                .orElse("");
    }

    private List<EndpointInfo> extractEndpoints(String className,
                                                String classFqn,
                                                String sourcePath,
                                                String basePath,
                                                String baseConsumes,
                                                String baseProduces,
                                                String baseAuth,
                                                String baseValidation,
                                                MethodDeclaration method) {
        List<EndpointInfo> list = new ArrayList<>();
        String methodDesc = extractJavadoc(method.getJavadocComment().orElse(null));

        for (AnnotationExpr ann : method.getAnnotations()) {
            String annName = ann.getNameAsString();
            String httpMethod = switch (annName) {
                case "GetMapping" -> "GET";
                case "PostMapping" -> "POST";
                case "PutMapping" -> "PUT";
                case "DeleteMapping" -> "DELETE";
                case "PatchMapping" -> "PATCH";
                case "RequestMapping" -> extractRequestMappingMethod(ann);
                default -> null;
            };
            if (httpMethod == null) {
                continue;
            }
            String path = mergePaths(basePath, extractPathValue(ann));
            String consumes = mergeCsv(baseConsumes, extractConsumesOrProduces(ann, "consumes"));
            String produces = mergeCsv(baseProduces, extractConsumesOrProduces(ann, "produces"));
            String auth = mergeCsv(baseAuth, extractAuth(method));
            String validation = mergeCsv(baseValidation, extractValidation(null, method));
            String exceptions = extractExceptions(method);
            list.add(new EndpointInfo(
                    httpMethod,
                    path,
                    className,
                    classFqn,
                    method.getNameAsString(),
                    method.getDeclarationAsString(false, false, false),
                    methodDesc,
                    sourcePath,
                    emptyToNull(consumes),
                    emptyToNull(produces),
                    emptyToNull(auth),
                    emptyToNull(validation),
                    emptyToNull(exceptions)
            ));
        }
        return list;
    }

    private String extractRequestMappingMethod(AnnotationExpr ann) {
        if (ann.isNormalAnnotationExpr()) {
            NormalAnnotationExpr normal = ann.asNormalAnnotationExpr();
            for (MemberValuePair pair : normal.getPairs()) {
                if ("method".equals(pair.getNameAsString())) {
                    String value = pair.getValue().toString();
                    if (value.contains("GET")) return "GET";
                    if (value.contains("POST")) return "POST";
                    if (value.contains("PUT")) return "PUT";
                    if (value.contains("DELETE")) return "DELETE";
                    if (value.contains("PATCH")) return "PATCH";
                }
            }
        }
        return "GET";
    }

    private String extractConsumesOrProduces(ClassOrInterfaceDeclaration clazz, String key) {
        return clazz.getAnnotationByName("RequestMapping")
                .map(a -> extractConsumesOrProduces(a, key))
                .orElse(null);
    }

    private String extractConsumesOrProduces(AnnotationExpr ann, String key) {
        if (!ann.isNormalAnnotationExpr()) {
            return null;
        }
        NormalAnnotationExpr normal = ann.asNormalAnnotationExpr();
        for (MemberValuePair pair : normal.getPairs()) {
            if (key.equals(pair.getNameAsString())) {
                return extractCsv(pair.getValue());
            }
        }
        return null;
    }

    private String extractCsv(Expression value) {
        if (value.isArrayInitializerExpr()) {
            ArrayInitializerExpr arr = value.asArrayInitializerExpr();
            return arr.getValues().stream()
                    .map(Expression::toString)
                    .map(this::stripQuotes)
                    .collect(Collectors.joining(", "));
        }
        return stripQuotes(value.toString());
    }

    private String extractAuth(NodeWithAnnotations<?> node) {
        List<String> auth = new ArrayList<>();
        node.getAnnotations().forEach(a -> {
            String name = a.getNameAsString();
            if ("PreAuthorize".equals(name) || "Secured".equals(name) || "RolesAllowed".equals(name)) {
                auth.add(a.toString());
            }
        });
        return auth.isEmpty() ? null : String.join(", ", auth);
    }

    private String extractValidation(ClassOrInterfaceDeclaration clazz, MethodDeclaration method) {
        Set<String> validations = new LinkedHashSet<>();
        if (clazz != null) {
            clazz.getAnnotations().forEach(a -> {
                if ("Validated".equals(a.getNameAsString())) {
                    validations.add("@Validated");
                }
            });
        }
        if (method != null) {
            method.getParameters().forEach(p -> {
                p.getAnnotations().forEach(a -> {
                    String name = a.getNameAsString();
                    if ("Valid".equals(name) || "NotNull".equals(name) || "NotBlank".equals(name)
                            || "NotEmpty".equals(name) || "Size".equals(name) || "Pattern".equals(name)
                            || "Email".equals(name)) {
                        validations.add("@" + name);
                    }
                });
            });
        }
        return validations.isEmpty() ? null : String.join(", ", validations);
    }

    private String extractExceptions(MethodDeclaration method) {
        Set<String> exceptions = new LinkedHashSet<>();
        method.getThrownExceptions().forEach(t -> exceptions.add(t.asString()));
        method.findAll(com.github.javaparser.ast.stmt.ThrowStmt.class).forEach(t -> {
            Expression expr = t.getExpression();
            if (expr.isObjectCreationExpr()) {
                exceptions.add(expr.asObjectCreationExpr().getType().asString());
            }
        });
        return exceptions.isEmpty() ? null : String.join(", ", exceptions);
    }

    private String mergeCsv(String left, String right) {
        if (!StringUtils.hasText(left)) {
            return right;
        }
        if (!StringUtils.hasText(right)) {
            return left;
        }
        if (left.contains(right)) {
            return left;
        }
        return left + ", " + right;
    }

    private String emptyToNull(String value) {
        return StringUtils.hasText(value) ? value : null;
    }

    private String extractPathValue(AnnotationExpr ann) {
        if (ann.isSingleMemberAnnotationExpr()) {
            return stripQuotes(ann.asSingleMemberAnnotationExpr().getMemberValue().toString());
        }
        if (ann.isNormalAnnotationExpr()) {
            NormalAnnotationExpr normal = ann.asNormalAnnotationExpr();
            for (MemberValuePair pair : normal.getPairs()) {
                if ("value".equals(pair.getNameAsString()) || "path".equals(pair.getNameAsString())) {
                    return stripQuotes(pair.getValue().toString());
                }
            }
        }
        return "";
    }

    private String mergePaths(String base, String path) {
        String left = StringUtils.hasText(base) ? base.trim() : "";
        String right = StringUtils.hasText(path) ? path.trim() : "";
        if (!left.startsWith("/")) left = "/" + left;
        if (left.endsWith("/")) left = left.substring(0, left.length() - 1);
        if (!right.startsWith("/")) right = "/" + right;
        if ("/".equals(left)) left = "";
        if ("/".equals(right)) right = "";
        String merged = left + right;
        return merged.isEmpty() ? "/" : merged;
    }

    private String stripQuotes(String value) {
        String trimmed = value.trim();
        if (trimmed.startsWith("\"") && trimmed.endsWith("\"")) {
            return trimmed.substring(1, trimmed.length() - 1);
        }
        return trimmed;
    }

    private boolean hasAnnotation(NodeWithAnnotations<?> node, String name) {
        return node.getAnnotations().stream().anyMatch(a -> a.getNameAsString().equals(name));
    }

    private String extractJavadoc(JavadocComment comment) {
        if (comment == null) {
            return "";
        }
        return comment.parse().getDescription().toText().replace("\n", " ").trim();
    }

    private List<ExternalCall> findExternalCalls(MethodDeclaration method, String className) {
        List<ExternalCall> calls = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        method.findAll(MethodCallExpr.class).forEach(call -> {
            String name = call.getNameAsString();
            String scope = call.getScope().map(Object::toString).orElse("");
            String source = className + "." + method.getNameAsString();
            if ("send".equals(name) && scope.toLowerCase().contains("kafka")) {
                addCall(calls, seen, new ExternalCall("Kafka", scope, source));
            }
            if (name.toLowerCase().contains("exchange") || name.toLowerCase().contains("getforentity")) {
                addCall(calls, seen, new ExternalCall("REST", scope, source));
            }
            if (scope.contains("webClient")) {
                addCall(calls, seen, new ExternalCall("WebClient", scope, source));
            }
            if (isJdbcCall(name, scope)) {
                addCall(calls, seen, new ExternalCall("JDBC/SQL", scope.isBlank() ? name : scope, source));
            }
        });
        method.findAll(StringLiteralExpr.class).forEach(lit -> {
            String text = lit.asString();
            if (looksLikeSql(text)) {
                String source = className + "." + method.getNameAsString();
                String target = truncate(text.replaceAll("\\s+", " ").trim(), 120);
                addCall(calls, seen, new ExternalCall("SQL", target, source));
            }
        });
        return calls;
    }

    private void addCall(List<ExternalCall> calls, Set<String> seen, ExternalCall call) {
        String key = call.getType() + "|" + call.getTarget() + "|" + call.getSourceMethod();
        if (seen.add(key)) {
            calls.add(call);
        }
    }

    private boolean isJdbcCall(String name, String scope) {
        String n = name.toLowerCase();
        String s = scope.toLowerCase();
        if (n.contains("preparestatement") || n.contains("createstatement")) {
            return true;
        }
        if (n.startsWith("execute")) {
            return true;
        }
        if (s.contains("jdbc") || s.contains("connection") || s.contains("statement") || s.contains("datasource")) {
            return true;
        }
        return false;
    }

    private boolean looksLikeSql(String text) {
        if (text == null) {
            return false;
        }
        String t = text.trim().toLowerCase();
        if (t.length() < 6) {
            return false;
        }
        return t.startsWith("select ") || t.startsWith("insert ") || t.startsWith("update ")
                || t.startsWith("delete ") || t.startsWith("with ") || t.startsWith("create ")
                || t.startsWith("alter ") || t.startsWith("drop ");
    }

    private String truncate(String value, int max) {
        if (value == null) {
            return "";
        }
        return value.length() <= max ? value : value.substring(0, max) + "...";
    }

    private List<Edge> extractDependencyEdges(ClassOrInterfaceDeclaration clazz, String className) {
        List<Edge> edges = new ArrayList<>();
        for (FieldDeclaration field : clazz.getFields()) {
            if (!field.getVariables().isEmpty()) {
                String target = field.getVariables().get(0).getType().asString();
                edges.add(new Edge(className, target));
            }
        }
        for (ConstructorDeclaration ctor : clazz.getConstructors()) {
            ctor.getParameters().forEach(param -> edges.add(new Edge(className, param.getType().asString())));
        }
        return edges;
    }

    private List<MethodCallEdge> findMethodCalls(MethodDeclaration method,
                                                 String currentClassFqn,
                                                 Map<String, ClassInfo> classes,
                                                 Map<String, String> simpleToFqn) {
        List<MethodCallEdge> edges = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        ClassInfo current = classes.get(currentClassFqn);
        String currentMethod = currentClassFqn + "#" + method.getNameAsString();

        method.findAll(MethodCallExpr.class).forEach(call -> {
            String targetClass = resolveTargetClass(call, current, simpleToFqn);
            if (targetClass == null) {
                return;
            }
            ClassInfo targetInfo = classes.get(targetClass);
            if (targetInfo == null) {
                return;
            }
            String methodName = call.getNameAsString();
            if (!targetInfo.methods.contains(methodName)) {
                return;
            }
            String targetMethod = targetClass + "#" + methodName;
            String key = currentMethod + "->" + targetMethod;
            if (seen.add(key)) {
                edges.add(new MethodCallEdge(currentMethod, targetMethod));
            }
        });
        return edges;
    }

    private String resolveTargetClass(MethodCallExpr call, ClassInfo current, Map<String, String> simpleToFqn) {
        Optional<Expression> scopeOpt = call.getScope();
        if (scopeOpt.isEmpty()) {
            return current == null ? null : current.fqn;
        }

        Expression scope = scopeOpt.get();
        if (scope.isNameExpr()) {
            String name = scope.asNameExpr().getNameAsString();
            if ("this".equals(name)) {
                return current == null ? null : current.fqn;
            }
            String fqn = simpleToFqn.get(name);
            if (fqn != null) {
                return fqn;
            }
            if (current != null) {
                String type = current.fields.get(name);
                if (type != null) {
                    return simpleToFqn.getOrDefault(type, type);
                }
            }
        }

        if (scope.isFieldAccessExpr()) {
            String name = scope.asFieldAccessExpr().getNameAsString();
            if (current != null) {
                String type = current.fields.get(name);
                if (type != null) {
                    return simpleToFqn.getOrDefault(type, type);
                }
            }
        }

        return null;
    }

    public static class ParsedProject {
        private final List<EndpointInfo> endpoints;
        private final List<MethodDoc> methods;
        private final List<ExternalCall> externalCalls;
        private final List<MethodCallEdge> methodCalls;
        private final List<Edge> edges;
        private final int filesScanned;
        private final Map<String, String> classRoles;
        private final Map<String, String> classRolesFqn;
        private final Map<String, String> classDocs;
        private final Map<String, String> simpleToFqn;
        private final List<Path> testFiles;

        public ParsedProject(List<EndpointInfo> endpoints,
                             List<MethodDoc> methods,
                             List<ExternalCall> externalCalls,
                             List<MethodCallEdge> methodCalls,
                             List<Edge> edges,
                             int filesScanned,
                             Map<String, String> classRoles,
                             Map<String, String> classRolesFqn,
                             Map<String, String> classDocs,
                             Map<String, String> simpleToFqn,
                             List<Path> testFiles) {
            this.endpoints = endpoints;
            this.methods = methods;
            this.externalCalls = externalCalls;
            this.methodCalls = methodCalls;
            this.edges = edges;
            this.filesScanned = filesScanned;
            this.classRoles = classRoles;
            this.classRolesFqn = classRolesFqn;
            this.classDocs = classDocs;
            this.simpleToFqn = simpleToFqn;
            this.testFiles = testFiles;
        }

        public List<EndpointInfo> getEndpoints() {
            return endpoints;
        }

        public List<MethodDoc> getMethods() {
            return methods;
        }

        public List<ExternalCall> getExternalCalls() {
            return externalCalls;
        }

        public List<MethodCallEdge> getMethodCalls() {
            return methodCalls;
        }

        public List<Edge> getEdges() {
            return edges;
        }

        public int getFilesScanned() {
            return filesScanned;
        }

        public Map<String, String> getClassRoles() {
            return classRoles;
        }

        public Map<String, String> getClassRolesFqn() {
            return classRolesFqn;
        }

        public Map<String, String> getClassDocs() {
            return classDocs;
        }

        public Map<String, String> getSimpleToFqn() {
            return simpleToFqn;
        }

        public List<Path> getTestFiles() {
            return testFiles;
        }
    }

    private static class ClassInfo {
        private final String fqn;
        private final String simpleName;
        private final Set<String> methods = new HashSet<>();
        private final Map<String, String> fields = new HashMap<>();
        private final Set<String> constructorTypes = new HashSet<>();

        private ClassInfo(String fqn, String simpleName) {
            this.fqn = fqn;
            this.simpleName = simpleName;
        }
    }

    public static class Edge {
        private final String from;
        private final String to;

        public Edge(String from, String to) {
            this.from = from;
            this.to = to;
        }

        public String getFrom() {
            return from;
        }

        public String getTo() {
            return to;
        }
    }
}

package com.autodoc.service;

import com.autodoc.model.EndpointInfo;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Service;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class EvaluationService {
    private final ObjectMapper objectMapper = new ObjectMapper();

    public Map<String, Object> evaluate(ParserService.ParsedProject project, Path repoRoot) {
        try {
            Path golden = repoRoot.resolve(".autodoc/golden.json");
            if (!Files.exists(golden)) {
                return Map.of("evaluation", "no golden set");
            }
            GoldenSet set = objectMapper.readValue(golden.toFile(), GoldenSet.class);
            Set<String> expected = set.endpoints.stream()
                    .map(e -> e.method + " " + e.path)
                    .collect(Collectors.toSet());
            Set<String> actual = project.getEndpoints().stream()
                    .map(e -> e.getHttpMethod() + " " + e.getPath())
                    .collect(Collectors.toSet());

            int truePositives = (int) actual.stream().filter(expected::contains).count();
            int falsePositives = actual.size() - truePositives;
            int falseNegatives = expected.size() - truePositives;

            double precision = actual.isEmpty() ? 0.0 : (double) truePositives / actual.size();
            double recall = expected.isEmpty() ? 0.0 : (double) truePositives / expected.size();

            Map<String, Object> metrics = new HashMap<>();
            metrics.put("precision", precision);
            metrics.put("recall", recall);
            metrics.put("truePositives", truePositives);
            metrics.put("falsePositives", falsePositives);
            metrics.put("falseNegatives", falseNegatives);
            return metrics;
        } catch (Exception ex) {
            return Map.of("evaluation", "failed: " + ex.getMessage());
        }
    }

    public static class GoldenSet {
        public List<GoldenEndpoint> endpoints;
    }

    public static class GoldenEndpoint {
        public String method;
        public String path;
    }
}

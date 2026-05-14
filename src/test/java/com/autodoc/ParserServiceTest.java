package com.autodoc;

import com.autodoc.config.AutodocProperties;
import com.autodoc.service.ParserService;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class ParserServiceTest {
    @Test
    void extractsEndpoints() throws Exception {
        AutodocProperties props = new AutodocProperties();
        props.setMaxFiles(100);
        ParserService parserService = new ParserService(props);

        Path tempDir = Files.createTempDirectory("autodoc-test");
        Path javaFile = tempDir.resolve("DemoController.java");
        Files.writeString(javaFile, """
                import org.springframework.web.bind.annotation.GetMapping;
                import org.springframework.web.bind.annotation.RequestMapping;
                import org.springframework.web.bind.annotation.RestController;

                @RestController
                @RequestMapping("/api")
                class DemoController {
                    @GetMapping("/hello")
                    public String hello() { return "hi"; }
                }
                """);

        ParserService.ParsedProject project = parserService.parseProject(tempDir);
        assertFalse(project.getEndpoints().isEmpty());
        assertTrue(project.getEndpoints().stream().anyMatch(e -> "/api/hello".equals(e.getPath())));
    }
}

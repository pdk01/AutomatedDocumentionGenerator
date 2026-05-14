package com.autodoc.service;

import com.autodoc.config.AutodocProperties;
import com.autodoc.model.AnalysisRequest;
import org.apache.commons.compress.archivers.zip.ZipArchiveEntry;
import org.apache.commons.compress.archivers.zip.ZipFile;
import org.eclipse.jgit.api.Git;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.*;
import java.util.Enumeration;

@Service
public class RepoService {
    private final AutodocProperties properties;

    public RepoService(AutodocProperties properties) {
        this.properties = properties;
    }

    public Path prepareRepository(AnalysisRequest request) throws Exception {
        String workdir = properties.getWorkdir();
        if (!StringUtils.hasText(workdir)) {
            workdir = Paths.get(System.getProperty("java.io.tmpdir"), "autodoc").toString();
        }
        Path baseDir = Paths.get(workdir);
        Files.createDirectories(baseDir);
        Path workDir = Files.createTempDirectory(baseDir, "repo-");

        if (StringUtils.hasText(request.getGithubUrl())) {
            cloneRepo(request.getGithubUrl(), workDir);
            return workDir;
        }

        if (request.getUploadedArchive() != null) {
            unzipArchive(request.getUploadedArchive(), workDir);
            return workDir;
        }

        throw new IllegalArgumentException("No repository source provided");
    }

    private void cloneRepo(String githubUrl, Path destination) throws Exception {
        Git.cloneRepository()
                .setURI(githubUrl)
                .setDirectory(destination.toFile())
                .call();
    }

    private void unzipArchive(Path archive, Path destination) throws IOException {
        try (ZipFile zip = new ZipFile(archive.toFile())) {
            Enumeration<ZipArchiveEntry> entries = zip.getEntries();
            while (entries.hasMoreElements()) {
                ZipArchiveEntry entry = entries.nextElement();
                Path target = destination.resolve(entry.getName()).normalize();
                if (!target.startsWith(destination)) {
                    continue;
                }
                if (entry.isDirectory()) {
                    Files.createDirectories(target);
                } else {
                    Files.createDirectories(target.getParent());
                    try (InputStream input = zip.getInputStream(entry)) {
                        Files.copy(input, target, StandardCopyOption.REPLACE_EXISTING);
                    }
                }
            }
        }
    }

    public void cleanup(Path path) {
        try {
            if (path == null || !Files.exists(path)) {
                return;
            }
            if (Files.isDirectory(path)) {
                Files.walk(path)
                        .sorted((a, b) -> b.compareTo(a))
                        .forEach(p -> {
                            try {
                                Files.deleteIfExists(p);
                            } catch (IOException ignored) {
                            }
                        });
            } else {
                Files.deleteIfExists(path);
            }
        } catch (IOException ignored) {
        }
    }
}

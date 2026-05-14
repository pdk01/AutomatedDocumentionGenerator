package com.autodoc.service;

import com.autodoc.model.AnalysisResult;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

@Service
public class ZipService {
    private final ObjectMapper objectMapper = new ObjectMapper();
    private final PdfService pdfService;

    public ZipService(PdfService pdfService) {
        this.pdfService = pdfService;
    }

    public byte[] createZip(AnalysisResult result) {
        try (ByteArrayOutputStream baos = new ByteArrayOutputStream();
             ZipOutputStream zip = new ZipOutputStream(baos, StandardCharsets.UTF_8)) {

            writeEntry(zip, "summary.md", result.getSummaryMarkdown());
            writeEntry(zip, "analysis.json", objectMapper.writerWithDefaultPrettyPrinter().writeValueAsString(result));
            writeEntry(zip, "report.pdf", pdfService.createPdf(result));

            if (result.getDocumentationIndexMarkdown() != null) {
                writeEntry(zip, "documentation/README.md", result.getDocumentationIndexMarkdown());
            }
            if (result.getControllerDocs() != null) {
                for (Map.Entry<String, String> entry : result.getControllerDocs().entrySet()) {
                    writeEntry(zip, "documentation/" + entry.getKey(), entry.getValue());
                }
            }

            if (result.getDiagrams() != null) {
                if (result.getDiagrams().getMermaid() != null) {
                    writeEntry(zip, "diagram.mmd", result.getDiagrams().getMermaid());
                }
                if (result.getDiagrams().getPlantUml() != null) {
                    writeEntry(zip, "diagram.puml", result.getDiagrams().getPlantUml());
                }
            }

            zip.finish();
            return baos.toByteArray();
        } catch (Exception ex) {
            return new byte[0];
        }
    }

    private void writeEntry(ZipOutputStream zip, String name, String content) throws Exception {
        if (content == null) {
            return;
        }
        ZipEntry entry = new ZipEntry(name);
        zip.putNextEntry(entry);
        zip.write(content.getBytes(StandardCharsets.UTF_8));
        zip.closeEntry();
    }

    private void writeEntry(ZipOutputStream zip, String name, byte[] content) throws Exception {
        if (content == null || content.length == 0) {
            return;
        }
        ZipEntry entry = new ZipEntry(name);
        zip.putNextEntry(entry);
        zip.write(content);
        zip.closeEntry();
    }
}

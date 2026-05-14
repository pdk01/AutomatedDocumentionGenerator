package com.autodoc.service;

import com.autodoc.model.AnalysisResult;
import com.lowagie.text.Document;
import com.lowagie.text.Font;
import com.lowagie.text.FontFactory;
import com.lowagie.text.Paragraph;
import com.lowagie.text.pdf.PdfWriter;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;

@Service
public class PdfService {
    private final ObjectMapper objectMapper = new ObjectMapper();

    public byte[] createPdf(AnalysisResult result) {
        try (ByteArrayOutputStream baos = new ByteArrayOutputStream()) {
            Document document = new Document();
            PdfWriter.getInstance(document, baos);
            document.open();

            Font titleFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 16);
            Font sectionFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 12);
            Font monoFont = FontFactory.getFont(FontFactory.COURIER, 9);
            Font bodyFont = FontFactory.getFont(FontFactory.HELVETICA, 10);

            document.add(new Paragraph("Autodoc Report", titleFont));
            document.add(new Paragraph("Project: " + safe(result.getProjectName()), bodyFont));
            document.add(new Paragraph(" "));

            document.add(new Paragraph("Summary (Markdown)", sectionFont));
            document.add(new Paragraph(safe(result.getSummaryMarkdown()), monoFont));
            document.add(new Paragraph(" "));

            if (result.getDocumentationIndexMarkdown() != null) {
                document.add(new Paragraph("Documentation Index", sectionFont));
                document.add(new Paragraph(result.getDocumentationIndexMarkdown(), monoFont));
                document.add(new Paragraph(" "));
            }

            if (result.getControllerDocs() != null && !result.getControllerDocs().isEmpty()) {
                document.add(new Paragraph("Controller Docs", sectionFont));
                for (String name : result.getControllerDocs().keySet()) {
                    document.add(new Paragraph(name, bodyFont));
                    document.add(new Paragraph(result.getControllerDocs().get(name), monoFont));
                    document.add(new Paragraph(" "));
                }
            }

            document.add(new Paragraph("Analysis JSON", sectionFont));
            String json = objectMapper.writerWithDefaultPrettyPrinter().writeValueAsString(result);
            document.add(new Paragraph(json, monoFont));
            document.add(new Paragraph(" "));

            if (result.getDiagrams() != null && result.getDiagrams().getMermaid() != null) {
                document.add(new Paragraph("Mermaid Diagram", sectionFont));
                document.add(new Paragraph(result.getDiagrams().getMermaid(), monoFont));
                document.add(new Paragraph(" "));
            }

            if (result.getDiagrams() != null && result.getDiagrams().getPlantUml() != null) {
                document.add(new Paragraph("PlantUML Diagram", sectionFont));
                document.add(new Paragraph(result.getDiagrams().getPlantUml(), monoFont));
                document.add(new Paragraph(" "));
            }

            document.close();
            return baos.toByteArray();
        } catch (Exception ex) {
            return new byte[0];
        }
    }

    private String safe(String value) {
        if (value == null) {
            return "";
        }
        return new String(value.getBytes(StandardCharsets.UTF_8), StandardCharsets.UTF_8);
    }
}

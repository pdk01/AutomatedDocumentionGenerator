package com.autodoc.service;

import com.autodoc.config.AutodocProperties;
import com.autodoc.model.AnalysisResult;
import jakarta.mail.internet.MimeMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;

@Service
public class EmailService {
    private static final Logger log = LoggerFactory.getLogger(EmailService.class);
    private final AutodocProperties properties;
    private final JavaMailSender mailSender;
    private final ZipService zipService;

    public EmailService(AutodocProperties properties, JavaMailSender mailSender, ZipService zipService) {
        this.properties = properties;
        this.mailSender = mailSender;
        this.zipService = zipService;
    }

    public void sendResult(String recipient, AnalysisResult result) {
        if (!properties.getEmail().isEnabled()) {
            return;
        }
        try {
            byte[] zipBytes = zipService.createZip(result);
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true);
            helper.setTo(recipient);
            helper.setFrom(properties.getEmail().getFrom());
            helper.setSubject("Automated Documentation - " + result.getProjectName());
            helper.setText("Attached is your generated documentation package.", false);
            helper.addAttachment("autodoc-" + result.getProjectName() + ".zip", new ByteArrayResource(zipBytes));
            mailSender.send(message);
        } catch (Exception ex) {
            log.error("Email send failed for recipient {}: {}", recipient, ex.getMessage(), ex);
        }
    }

    public void sendTestEmail(String recipient) {
        if (!properties.getEmail().isEnabled()) {
            throw new IllegalStateException("Email is disabled. Set AUTODOC_EMAIL_ENABLED=true.");
        }
        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, false);
            helper.setTo(recipient);
            helper.setFrom(properties.getEmail().getFrom());
            helper.setSubject("Autodoc SMTP Test");
            helper.setText("This is a test email from Autodoc.", false);
            mailSender.send(message);
        } catch (Exception ex) {
            log.error("Test email failed for recipient {}: {}", recipient, ex.getMessage(), ex);
            throw new IllegalStateException("Test email failed: " + ex.getMessage(), ex);
        }
    }
}

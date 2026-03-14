package com.geston_abonnement.backend.service;

import jakarta.mail.internet.MimeMessage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;

import java.io.File;

@Service
@RequiredArgsConstructor
@Slf4j
public class EmailService {

    private final JavaMailSender mailSender;

    public void sendJsonFile(String toEmail, File jsonFile) {
        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true);

            helper.setTo(toEmail);
            helper.setSubject("Subscriptions JSON Export");
            helper.setText("Find attached the latest subscriptions JSON file.");

            helper.addAttachment(jsonFile.getName(), jsonFile);

            mailSender.send(message);

            log.info("📧 Email sent with JSON attachment to {}", toEmail);

        } catch (Exception e) {
            log.error("❌ Failed to send email with JSON attachment", e);
        }
    }
}

package com.tfmsp.backend.service;

import java.time.Duration;
import java.util.List;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import com.tfmsp.backend.enums.OtpPurpose;

@Service
public class EmailService {

    private static final Logger log = LoggerFactory.getLogger(EmailService.class);
    private static final String BREVO_URL = "https://api.brevo.com/v3/smtp/email";

    private final JavaMailSender mailSender;
    private final String from;
    private final String brevoKey;
    private final RestClient http;

    public EmailService(JavaMailSender mailSender,
                        @Value("${app.mail.from:}") String from,
                        @Value("${app.brevo.api-key:}") String brevoKey) {
        this.mailSender = mailSender;
        this.from = from;
        this.brevoKey = brevoKey;
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofSeconds(5));
        factory.setReadTimeout(Duration.ofSeconds(10));
        this.http = RestClient.builder().requestFactory(factory).build();
    }

    /** Sends the OTP by email. Never throws: a mail problem must not break registration. */
    public void sendOtp(String to, OtpPurpose purpose, String otp) {
        if (from == null || from.isBlank()) {
            return; // mail not configured, the console log is used instead
        }
        String subject = purpose == OtpPurpose.PASSWORD_RESET
                ? "Milan password reset code"
                : "Your Milan verification code";
        String body = "Your Milan code is: " + otp
                + "\n\nIt is valid for 5 minutes. If you did not request it, ignore this email.";
        try {
            if (brevoKey != null && !brevoKey.isBlank()) {
                sendWithBrevo(to, subject, body);   // HTTPS, works on Render free plan
            } else {
                sendWithSmtp(to, subject, body);    // local development
            }
        } catch (Exception e) {
            log.warn("Could not send OTP email to {}: {}", to, e.getMessage());
        }
    }

    private void sendWithBrevo(String to, String subject, String body) {
        Map<String, Object> payload = Map.of(
                "sender", Map.of("name", "Milan", "email", from),
                "to", List.of(Map.of("email", to)),
                "subject", subject,
                "textContent", body);
        http.post()
                .uri(BREVO_URL)
                .header("api-key", brevoKey)
                .body(payload)
                .retrieve()
                .toBodilessEntity();
    }

    private void sendWithSmtp(String to, String subject, String body) {
        SimpleMailMessage msg = new SimpleMailMessage();
        msg.setFrom(from);
        msg.setTo(to);
        msg.setSubject(subject);
        msg.setText(body);
        mailSender.send(msg);
    }
}
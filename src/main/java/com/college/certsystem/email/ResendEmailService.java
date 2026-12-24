package com.college.certsystem.email;

import com.college.certsystem.config.AppProperties;
import com.college.certsystem.entity.CertificateRequest;
import com.college.certsystem.entity.EmailNotification;
import com.college.certsystem.entity.EmailStatus;
import com.college.certsystem.repository.EmailNotificationRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;
import org.thymeleaf.TemplateEngine;
import org.thymeleaf.context.Context;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Resend REST API email service. Uses HTTPS exclusively (NO SMTP).
 */
@Service
public class ResendEmailService {

    private static final Logger log = LoggerFactory.getLogger(ResendEmailService.class);

    private final AppProperties appProperties;
    private final EmailNotificationRepository notificationRepository;
    private final TemplateEngine templateEngine;
    private final ObjectMapper objectMapper;
    private final RestClient restClient;

    public ResendEmailService(AppProperties appProperties,
                              EmailNotificationRepository notificationRepository,
                              TemplateEngine templateEngine,
                              ObjectMapper objectMapper) {
        this.appProperties = appProperties;
        this.notificationRepository = notificationRepository;
        this.templateEngine = templateEngine;
        this.objectMapper = objectMapper;
        this.restClient = RestClient.builder()
                .baseUrl(appProperties.getEmail().getResend().getApiBaseUrl())
                .build();
    }

    /**
     * Queue & immediately attempt delivery via Resend REST API. Failures are logged and never roll back workflows.
     */
    @Transactional
    public EmailNotification sendTemplatedEmail(String idempotencyKey,
                                                CertificateRequest request,
                                                String recipientEmail,
                                                String recipientName,
                                                String subject,
                                                String eventType,
                                                String templateName,
                                                Map<String, Object> variables) {
        // Idempotency check to prevent duplicate emails
        if (StringUtils.hasText(idempotencyKey)) {
            var existing = notificationRepository.findByIdempotencyKey(idempotencyKey);
            if (existing.isPresent()) {
                log.debug("Skipping duplicate email notification with idempotencyKey={}", idempotencyKey);
                return existing.get();
            }
        }

        Context ctx = new Context();
        ctx.setVariable("collegeName", appProperties.getCollege().getName());
        ctx.setVariable("collegeAddress", appProperties.getCollege().getAddress());
        ctx.setVariable("collegeEmail", appProperties.getCollege().getEmail());
        ctx.setVariable("baseUrl", appProperties.getBaseUrl());
        ctx.setVariable("recipientName", recipientName != null ? recipientName : "User");
        ctx.setVariable("subject", subject);
        if (variables != null) {
            variables.forEach(ctx::setVariable);
        }

        String htmlBody = templateEngine.process("emails/" + templateName, ctx);

        EmailNotification notif = new EmailNotification();
        notif.setIdempotencyKey(StringUtils.hasText(idempotencyKey) ? idempotencyKey : eventType + ":" + System.nanoTime());
        notif.setRequest(request);
        notif.setRequestNumber(request != null ? request.getRequestNumber() : null);
        notif.setRecipientEmail(recipientEmail);
        notif.setRecipientName(recipientName);
        notif.setSubject(subject);
        notif.setEventType(eventType);
        notif.setTemplateName(templateName);
        notif.setHtmlBody(htmlBody);
        notif.setProvider("resend");
        notif.setMaxRetries(appProperties.getEmail().getMaxRetries());
        notif.setStatus(EmailStatus.PENDING);

        notif = notificationRepository.save(notif);
        dispatchViaResend(notif);
        return notif;
    }

    @Transactional
    public EmailNotification retryNotification(Long id) {
        EmailNotification notif = notificationRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Email notification not found"));
        notif.setLastRetryAt(Instant.now());
        notif.setRetryCount(notif.getRetryCount() + 1);
        notif.setPermanentFailure(false);
        dispatchViaResend(notif);
        return notif;
    }

    @Transactional
    public void processRetryQueue(List<EmailNotification> candidates) {
        for (EmailNotification notif : candidates) {
            notif.setLastRetryAt(Instant.now());
            notif.setRetryCount(notif.getRetryCount() + 1);
            dispatchViaResend(notif);
        }
    }

    public Map<String, Object> testConnectivity() {
        Map<String, Object> result = new LinkedHashMap<>();
        String apiKey = appProperties.getEmail().getResend().getApiKey();
        result.put("provider", "resend");
        result.put("apiBaseUrl", appProperties.getEmail().getResend().getApiBaseUrl());
        result.put("fromEmail", appProperties.getEmail().getResend().getFromEmail());
        result.put("fromName", appProperties.getEmail().getResend().getFromName());
        result.put("apiKeyConfigured", StringUtils.hasText(apiKey));

        if (!StringUtils.hasText(apiKey)) {
            result.put("connected", false);
            result.put("message", "RESEND_API_KEY is not configured in environment variables.");
            return result;
        }
        try {
            ResponseEntity<String> resp = restClient.get()
                    .uri("/domains")
                    .header(HttpHeaders.AUTHORIZATION, "Bearer " + apiKey)
                    .retrieve()
                    .toEntity(String.class);
            result.put("connected", resp.getStatusCode().is2xxSuccessful());
            result.put("httpStatus", resp.getStatusCode().value());
            result.put("message", "Successfully connected to Resend API.");
        } catch (RestClientResponseException ex) {
            result.put("connected", false);
            result.put("httpStatus", ex.getStatusCode().value());
            result.put("message", "Resend API returned HTTP " + ex.getStatusCode().value() + ": " + ex.getResponseBodyAsString());
        } catch (Exception ex) {
            result.put("connected", false);
            result.put("message", "Connectivity check failed: " + ex.getMessage());
        }
        return result;
    }

    private void dispatchViaResend(EmailNotification notif) {
        String apiKey = appProperties.getEmail().getResend().getApiKey();
        if (!StringUtils.hasText(apiKey)) {
            notif.setStatus(EmailStatus.FAILED);
            notif.setPermanentFailure(false);
            notif.setLastError("RESEND_API_KEY is not configured. Email queued in database for manual resend.");
            notificationRepository.save(notif);
            return;
        }

        String fromEmail = appProperties.getEmail().getResend().getFromEmail();
        String fromName = appProperties.getEmail().getResend().getFromName();
        String fromHeader = StringUtils.hasText(fromName) ? fromName + " <" + fromEmail + ">" : fromEmail;

        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("from", fromHeader);
        payload.put("to", List.of(notif.getRecipientEmail()));
        payload.put("subject", notif.getSubject());
        payload.put("html", notif.getHtmlBody());

        try {
            ResponseEntity<String> resp = restClient.post()
                    .uri("/emails")
                    .header(HttpHeaders.AUTHORIZATION, "Bearer " + apiKey)
                    .header("Idempotency-Key", notif.getIdempotencyKey())
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(payload)
                    .retrieve()
                    .toEntity(String.class);

            if (resp.getStatusCode().is2xxSuccessful() && resp.getBody() != null) {
                JsonNode json = objectMapper.readTree(resp.getBody());
                if (json.has("id")) {
                    notif.setProviderMessageId(json.get("id").asText());
                }
                notif.setStatus(EmailStatus.SENT);
                notif.setSentAt(Instant.now());
                notif.setLastError(null);
                log.info("Resend email sent id={} to={} event={}", notif.getProviderMessageId(), notif.getRecipientEmail(), notif.getEventType());
            } else {
                notif.setStatus(EmailStatus.FAILED);
                notif.setLastError("Unexpected HTTP status: " + resp.getStatusCode().value());
            }
        } catch (RestClientResponseException ex) {
            int code = ex.getStatusCode().value();
            notif.setStatus(EmailStatus.FAILED);
            notif.setLastError("HTTP " + code + ": " + truncate(ex.getResponseBodyAsString(), 1000));
            // 4xx (except 429) are permanent validation/auth/domain errors; do not retry indefinitely
            notif.setPermanentFailure(code >= 400 && code < 500 && code != 429);
            log.warn("Resend API error for {} (permanent={}): {}", notif.getRecipientEmail(), notif.isPermanentFailure(), notif.getLastError());
        } catch (Exception ex) {
            notif.setStatus(EmailStatus.FAILED);
            notif.setPermanentFailure(false);
            notif.setLastError(truncate(ex.getMessage(), 1000));
            log.warn("Resend send failed for {}: {}", notif.getRecipientEmail(), ex.getMessage());
        }
        notificationRepository.save(notif);
    }

    @Transactional
    public void handleWebhookEvent(String eventType, String emailId) {
        if (!StringUtils.hasText(emailId)) return;
        notificationRepository.findByProviderMessageId(emailId).ifPresent(n -> {
            switch (eventType) {
                case "email.delivered" -> {
                    n.setStatus(EmailStatus.DELIVERED);
                    n.setDeliveredAt(Instant.now());
                }
                case "email.bounced" -> {
                    n.setStatus(EmailStatus.BOUNCED);
                    n.setPermanentFailure(true);
                    n.setLastError("Email bounced (reported by Resend webhook)");
                }
                case "email.delivery_delayed" -> n.setLastError("Delivery delayed (reported by Resend webhook)");
                default -> { /* ignore other events */ }
            }
            notificationRepository.save(n);
        });
    }

    private String truncate(String s, int max) {
        if (s == null) return "";
        return s.length() <= max ? s : s.substring(0, max);
    }
}

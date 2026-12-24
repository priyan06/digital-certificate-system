package com.college.certsystem.controller;

import com.college.certsystem.config.AppProperties;
import com.college.certsystem.dto.Dtos;
import com.college.certsystem.email.ResendEmailService;
import com.college.certsystem.entity.EmailNotification;
import com.college.certsystem.entity.EmailStatus;
import com.college.certsystem.repository.EmailNotificationRepository;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;

import java.util.LinkedHashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/admin/emails")
public class AdminEmailController {

    private final AppProperties appProperties;
    private final ResendEmailService resendEmailService;
    private final EmailNotificationRepository emailRepository;

    public AdminEmailController(AppProperties appProperties,
                                ResendEmailService resendEmailService,
                                EmailNotificationRepository emailRepository) {
        this.appProperties = appProperties;
        this.resendEmailService = resendEmailService;
        this.emailRepository = emailRepository;
    }

    @GetMapping("/config")
    public Map<String, Object> config() {
        // NEVER expose the Resend API key
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("provider", "resend");
        map.put("apiBaseUrl", appProperties.getEmail().getResend().getApiBaseUrl());
        map.put("fromEmail", appProperties.getEmail().getResend().getFromEmail());
        map.put("fromName", appProperties.getEmail().getResend().getFromName());
        map.put("apiKeyConfigured", StringUtils.hasText(appProperties.getEmail().getResend().getApiKey()));
        map.put("maxRetries", appProperties.getEmail().getMaxRetries());
        map.put("totalSent", emailRepository.countByStatus(EmailStatus.SENT));
        map.put("totalDelivered", emailRepository.countByStatus(EmailStatus.DELIVERED));
        map.put("totalFailed", emailRepository.countByStatus(EmailStatus.FAILED));
        map.put("totalBounced", emailRepository.countByStatus(EmailStatus.BOUNCED));
        return map;
    }

    @PostMapping("/test-connectivity")
    public Map<String, Object> testConnectivity() {
        return resendEmailService.testConnectivity();
    }

    @PostMapping("/test-send")
    public Dtos.EmailNotificationDto sendTestEmail(@Valid @RequestBody Dtos.TestEmailRequest req) {
        Map<String, Object> vars = Map.of(
                "title", "Resend API Test Email",
                "message", "This is a test email sent from the College Digital Certificate System using the Resend REST API (no SMTP).",
                "highlightLabel", "Provider Status",
                "highlightValue", "Resend HTTPS API integration is active."
        );
        EmailNotification n = resendEmailService.sendTemplatedEmail(
                "TEST_EMAIL:" + System.currentTimeMillis(), null,
                req.recipientEmail().trim(), "Administrator",
                "Test Email - Digital Certificate System",
                "TEST_EMAIL", "notification", vars
        );
        return toDto(n);
    }

    @GetMapping("/history")
    public Page<Dtos.EmailNotificationDto> history(
            @RequestParam(required = false) EmailStatus status,
            @RequestParam(required = false) String search,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return emailRepository.search(status, search, PageRequest.of(page, Math.min(size, 100))).map(this::toDto);
    }

    @PostMapping("/{id}/retry")
    public Dtos.EmailNotificationDto retry(@PathVariable Long id) {
        return toDto(resendEmailService.retryNotification(id));
    }

    private Dtos.EmailNotificationDto toDto(EmailNotification e) {
        return new Dtos.EmailNotificationDto(
                e.getId(), e.getRequestNumber(), e.getRecipientEmail(), e.getRecipientName(),
                e.getSubject(), e.getEventType(), e.getStatus().name(), e.getProvider(),
                e.getProviderMessageId(), e.getRetryCount(), e.getMaxRetries(),
                e.isPermanentFailure(), e.getLastError(),
                e.getLastRetryAt(), e.getSentAt(), e.getDeliveredAt(), e.getCreatedAt()
        );
    }
}

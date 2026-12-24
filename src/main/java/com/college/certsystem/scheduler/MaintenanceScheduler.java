package com.college.certsystem.scheduler;

import com.college.certsystem.email.ResendEmailService;
import com.college.certsystem.entity.EmailNotification;
import com.college.certsystem.repository.EmailNotificationRepository;
import com.college.certsystem.repository.SigningTokenRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.PageRequest;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

@Component
public class MaintenanceScheduler {

    private static final Logger log = LoggerFactory.getLogger(MaintenanceScheduler.class);

    private final EmailNotificationRepository emailRepository;
    private final ResendEmailService emailService;
    private final SigningTokenRepository tokenRepository;

    public MaintenanceScheduler(EmailNotificationRepository emailRepository,
                                ResendEmailService emailService,
                                SigningTokenRepository tokenRepository) {
        this.emailRepository = emailRepository;
        this.emailService = emailService;
        this.tokenRepository = tokenRepository;
    }

    /**
     * Retries transient failed email notifications every 5 minutes (permanent failures are excluded).
     */
    @Scheduled(fixedDelayString = "PT5M", initialDelayString = "PT2M")
    public void retryFailedEmails() {
        List<EmailNotification> retryable = emailRepository.findRetryableFailures(PageRequest.of(0, 10));
        if (!retryable.isEmpty()) {
            log.info("Retrying {} transient failed email notification(s)", retryable.size());
            emailService.processRetryQueue(retryable);
        }
    }

    /**
     * Periodically marks expired unused signing tokens as invalidated.
     */
    @Scheduled(fixedDelayString = "PT15M", initialDelayString = "PT1M")
    @Transactional
    public void expireSigningTokens() {
        int count = tokenRepository.invalidateExpiredTokens(Instant.now());
        if (count > 0) {
            log.info("Invalidated {} expired signing token(s)", count);
        }
    }
}

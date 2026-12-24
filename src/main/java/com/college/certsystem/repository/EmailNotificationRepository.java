package com.college.certsystem.repository;

import com.college.certsystem.entity.EmailNotification;
import com.college.certsystem.entity.EmailStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface EmailNotificationRepository extends JpaRepository<EmailNotification, Long> {
    Optional<EmailNotification> findByIdempotencyKey(String idempotencyKey);
    Optional<EmailNotification> findByProviderMessageId(String providerMessageId);
    long countByStatus(EmailStatus status);

    @Query("""
        SELECT e FROM EmailNotification e
        WHERE (:status IS NULL OR e.status = :status)
          AND (:search IS NULL OR :search = ''
               OR LOWER(e.recipientEmail) LIKE LOWER(CONCAT('%', :search, '%'))
               OR LOWER(e.subject) LIKE LOWER(CONCAT('%', :search, '%'))
               OR LOWER(COALESCE(e.requestNumber, '')) LIKE LOWER(CONCAT('%', :search, '%')))
        ORDER BY e.createdAt DESC
    """)
    Page<EmailNotification> search(@Param("status") EmailStatus status, @Param("search") String search, Pageable pageable);

    @Query("SELECT e FROM EmailNotification e WHERE e.status = 'FAILED' AND e.permanentFailure = false AND e.retryCount < e.maxRetries ORDER BY e.createdAt ASC")
    List<EmailNotification> findRetryableFailures(Pageable pageable);
}

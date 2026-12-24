package com.college.certsystem.dto;

import jakarta.validation.constraints.*;
import java.time.Instant;
import java.util.List;
import java.util.Map;

public final class Dtos {
    private Dtos() {}

    // Auth
    public record LoginRequest(@NotBlank @Email String email, @NotBlank String password) {}
    public record ChangePasswordRequest(@NotBlank String currentPassword, @NotBlank String newPassword) {}
    public record UserInfoResponse(String email, String fullName, String role, Long studentId, boolean mustChangePassword) {}

    // Student
    public record CreateStudentRequest(
            @NotBlank @Size(max = 50) String registrationNumber,
            @NotBlank @Size(max = 150) String fullName,
            @NotBlank @Email @Size(max = 180) String email,
            @Size(max = 25) String mobileNumber,
            @NotBlank @Size(max = 120) String department,
            @NotBlank @Size(max = 120) String course,
            @NotBlank @Size(max = 30) String academicYear,
            @NotNull @Min(1950) @Max(2100) Integer admissionYear,
            String temporaryPassword
    ) {}

    public record UpdateStudentRequest(
            @NotBlank @Size(max = 150) String fullName,
            @Size(max = 25) String mobileNumber,
            @NotBlank @Size(max = 120) String department,
            @NotBlank @Size(max = 120) String course,
            @NotBlank @Size(max = 30) String academicYear,
            @NotNull @Min(1950) @Max(2100) Integer admissionYear
    ) {}

    public record UpdateStudentProfileRequest(
            @NotBlank @Size(max = 150) String fullName,
            @Size(max = 25) String mobileNumber
    ) {}

    public record StudentResponse(
            Long id, String registrationNumber, String fullName, String email,
            String mobileNumber, String department, String course,
            String academicYear, Integer admissionYear,
            boolean active, boolean mustChangePassword,
            Instant lastLoginAt, Instant createdAt, long totalRequests
    ) {}

    // Certificate catalog & templates
    public record CertificateTypeTemplateDto(
            Long typeId, Long templateId, String code, String name,
            String shortDescription, String category, Integer displayOrder,
            String heading, String bodyTemplate, String fieldsSchemaJson,
            String footerNote, boolean immutable
    ) {}

    public record TemplatePreviewRequest(
            @NotNull Long certificateTypeId,
            Map<String, String> fields
    ) {}

    // Requests
    public record SubmitCertificateRequest(
            @NotNull Long certificateTypeId,
            Map<String, String> fields
    ) {}

    public record SignatoryInput(
            @NotBlank @Size(max = 150) String name,
            @NotBlank @Size(max = 150) String designation,
            @NotBlank @Email @Size(max = 180) String email
    ) {}

    public record AdminReviewUpdateRequest(
            @NotBlank @Size(max = 200) String customHeading,
            @NotBlank String renderedBody,
            @Size(max = 500) String customFooterNote,
            String adminComments,
            SignatoryInput firstSignatory,
            SignatoryInput secondSignatory
    ) {}

    public record StartWorkflowRequest(
            @NotNull SignatoryInput firstSignatory,
            @NotNull SignatoryInput secondSignatory,
            String adminComments
    ) {}

    public record RejectRequest(@NotBlank @Size(max = 2000) String reason) {}
    public record RevokeCertificateRequest(@NotBlank @Size(max = 2000) String reason) {}
    public record ChatMessageRequest(@NotBlank @Size(max = 4000) String message) {}

    public record SignatoryDto(
            Long id, Integer signatoryOrder, String signatoryName,
            String designation, String email, String decision,
            String decisionComments, Instant decidedAt, boolean signed
    ) {}

    public record FieldValueDto(String key, String label, String value) {}

    public record HistoryItemDto(
            Long id, String actionName, String previousStatus, String newStatus,
            String performedBy, String performedRole, String comments,
            String rejectionReason, Instant createdAt
    ) {}

    public record ChatMessageDto(
            Long id, String senderName, String senderRole, String messageBody,
            boolean systemMessage, Instant createdAt
    ) {}

    public record IssuedCertificateDto(
            Long id, String certificateNumber, Long requestId, String requestNumber,
            String studentName, String registrationNumber, String course, String department,
            String certificateTypeName, String status, String verificationUrl,
            Instant issuedAt, Instant revokedAt, String revokedBy, String revocationReason,
            String firstSignatoryName, String firstSignatoryDesignation,
            String secondSignatoryName, String secondSignatoryDesignation,
            String qrDataUri
    ) {}

    public record CertificateRequestSummaryDto(
            Long id, String requestNumber, Long studentId, String studentName,
            String registrationNumber, Long certificateTypeId, String certificateTypeName,
            String status, Instant createdAt, Instant issuedAt, boolean contentLocked
    ) {}

    public record CertificateRequestDetailDto(
            Long id, String requestNumber, String status, boolean rejected, boolean readOnly,
            boolean contentLocked, Integer contentVersion,
            StudentResponse student,
            Long certificateTypeId, String certificateTypeName, String certificateTypeCode,
            String customHeading, String renderedBody, String customFooterNote,
            String adminComments, String rejectionReason, String rejectedByName,
            String rejectedByRole, Instant rejectedAt,
            Instant createdAt, Instant reviewedAt, Instant workflowStartedAt,
            Instant firstSignedAt, Instant secondSignedAt, Instant issuedAt,
            List<FieldValueDto> fields,
            List<SignatoryDto> signatories,
            List<HistoryItemDto> timeline,
            List<ChatMessageDto> messages,
            IssuedCertificateDto issuedCertificate
    ) {}

    // Signing staff page DTOs (minimal non-sensitive data)
    public record SigningContextDto(
            boolean valid, String invalidReason,
            String requestNumber, String certificateTypeName,
            String studentName, String registrationNumber, String course, String department,
            Integer signatoryOrder, String signatoryName, String designation,
            String collegeName, String collegeAddress,
            String certificatePreviewHtml, Instant expiresAt
    ) {}

    public record SigningApproveRequest(
            @NotBlank String signatureImageBase64,
            String comments
    ) {}

    public record SigningRejectRequest(@NotBlank @Size(max = 2000) String reason) {}

    // Public verification (strict privacy filtering)
    public record VerificationResponse(
            String verificationStatus, // VALID | REVOKED | INVALID CERTIFICATE
            String certificateNumber,
            String studentName,
            String registrationNumber,
            String course,
            String department,
            String certificateType,
            String collegeName,
            Instant issueDate,
            Instant revokedAt,
            String firstSignatoryName,
            String firstSignatoryDesignation,
            String secondSignatoryName,
            String secondSignatoryDesignation,
            String message
    ) {}

    // Admin Dashboard
    public record LabelCount(String label, long count) {}
    public record MonthlyStat(String month, long requests) {}
    public record AdminDashboardDto(
            long totalStudents,
            long totalRequests,
            long pendingRequests,
            long underReviewRequests,
            long awaitingFirstSignature,
            long awaitingSecondSignature,
            long awaitingFinalIssuance,
            long approvedCertificates,
            long rejectedRequests,
            long issuedCertificates,
            long avgProcessingDays,
            long avgProcessingHours,
            String avgProcessingFormatted,
            List<MonthlyStat> monthlyRequests,
            long totalApprovedForChart,
            long totalRejectedForChart,
            List<LabelCount> statusDistribution,
            List<LabelCount> certificateTypeCounts,
            List<CertificateRequestSummaryDto> recentRequests
    ) {}

    public record StudentDashboardDto(
            long totalRequests,
            long pendingRequests,
            long underReviewRequests,
            long awaitingFirstSignature,
            long awaitingSecondSignature,
            long approvedCertificates,
            long rejectedRequests,
            long issuedCertificates,
            List<CertificateRequestSummaryDto> recentRequests
    ) {}

    // Email admin
    public record TestEmailRequest(@NotBlank @Email String recipientEmail) {}
    public record EmailNotificationDto(
            Long id, String requestNumber, String recipientEmail, String recipientName,
            String subject, String eventType, String status, String provider,
            String providerMessageId, Integer retryCount, Integer maxRetries,
            boolean permanentFailure, String lastError,
            Instant lastRetryAt, Instant sentAt, Instant deliveredAt, Instant createdAt
    ) {}
}

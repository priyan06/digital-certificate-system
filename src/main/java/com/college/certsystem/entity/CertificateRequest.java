package com.college.certsystem.entity;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "certificate_requests")
public class CertificateRequest {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "request_number", nullable = false, unique = true, length = 50)
    private String requestNumber;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "student_id", nullable = false)
    private Student student;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "certificate_type_id", nullable = false)
    private CertificateType certificateType;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "certificate_template_id", nullable = false)
    private CertificateTemplate certificateTemplate;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 40)
    private RequestStatus status = RequestStatus.SUBMITTED;

    @Column(name = "custom_heading", nullable = false, length = 200)
    private String customHeading;

    @Column(name = "rendered_body", nullable = false, columnDefinition = "LONGTEXT")
    private String renderedBody;

    @Column(name = "custom_footer_note", length = 500)
    private String customFooterNote;

    @Column(name = "content_locked", nullable = false)
    private boolean contentLocked = false;

    @Column(name = "content_version", nullable = false)
    private Integer contentVersion = 1;

    @Column(name = "content_checksum", length = 64)
    private String contentChecksum;

    @Column(name = "admin_comments", columnDefinition = "TEXT")
    private String adminComments;

    @Column(name = "rejection_reason", columnDefinition = "TEXT")
    private String rejectionReason;

    @Column(name = "rejected_by_name", length = 150)
    private String rejectedByName;

    @Column(name = "rejected_by_role", length = 40)
    private String rejectedByRole;

    @Column(name = "rejected_at")
    private Instant rejectedAt;

    @Column(name = "reviewed_by", length = 180)
    private String reviewedBy;

    @Column(name = "reviewed_at")
    private Instant reviewedAt;

    @Column(name = "workflow_started_at")
    private Instant workflowStartedAt;

    @Column(name = "first_signed_at")
    private Instant firstSignedAt;

    @Column(name = "second_signed_at")
    private Instant secondSignedAt;

    @Column(name = "issued_at")
    private Instant issuedAt;

    @Column(name = "deleted", nullable = false)
    private boolean deleted = false;

    @Version
    @Column(name = "version", nullable = false)
    private Long version = 0L;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @OneToMany(mappedBy = "request", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<CertificateRequestField> fields = new ArrayList<>();

    @PrePersist
    protected void onCreate() {
        Instant now = Instant.now();
        this.createdAt = now;
        this.updatedAt = now;
    }

    @PreUpdate
    protected void onUpdate() {
        this.updatedAt = Instant.now();
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getRequestNumber() { return requestNumber; }
    public void setRequestNumber(String requestNumber) { this.requestNumber = requestNumber; }
    public Student getStudent() { return student; }
    public void setStudent(Student student) { this.student = student; }
    public CertificateType getCertificateType() { return certificateType; }
    public void setCertificateType(CertificateType certificateType) { this.certificateType = certificateType; }
    public CertificateTemplate getCertificateTemplate() { return certificateTemplate; }
    public void setCertificateTemplate(CertificateTemplate certificateTemplate) { this.certificateTemplate = certificateTemplate; }
    public RequestStatus getStatus() { return status; }
    public void setStatus(RequestStatus status) { this.status = status; }
    public String getCustomHeading() { return customHeading; }
    public void setCustomHeading(String customHeading) { this.customHeading = customHeading; }
    public String getRenderedBody() { return renderedBody; }
    public void setRenderedBody(String renderedBody) { this.renderedBody = renderedBody; }
    public String getCustomFooterNote() { return customFooterNote; }
    public void setCustomFooterNote(String customFooterNote) { this.customFooterNote = customFooterNote; }
    public boolean isContentLocked() { return contentLocked; }
    public void setContentLocked(boolean contentLocked) { this.contentLocked = contentLocked; }
    public Integer getContentVersion() { return contentVersion; }
    public void setContentVersion(Integer contentVersion) { this.contentVersion = contentVersion; }
    public String getContentChecksum() { return contentChecksum; }
    public void setContentChecksum(String contentChecksum) { this.contentChecksum = contentChecksum; }
    public String getAdminComments() { return adminComments; }
    public void setAdminComments(String adminComments) { this.adminComments = adminComments; }
    public String getRejectionReason() { return rejectionReason; }
    public void setRejectionReason(String rejectionReason) { this.rejectionReason = rejectionReason; }
    public String getRejectedByName() { return rejectedByName; }
    public void setRejectedByName(String rejectedByName) { this.rejectedByName = rejectedByName; }
    public String getRejectedByRole() { return rejectedByRole; }
    public void setRejectedByRole(String rejectedByRole) { this.rejectedByRole = rejectedByRole; }
    public Instant getRejectedAt() { return rejectedAt; }
    public void setRejectedAt(Instant rejectedAt) { this.rejectedAt = rejectedAt; }
    public String getReviewedBy() { return reviewedBy; }
    public void setReviewedBy(String reviewedBy) { this.reviewedBy = reviewedBy; }
    public Instant getReviewedAt() { return reviewedAt; }
    public void setReviewedAt(Instant reviewedAt) { this.reviewedAt = reviewedAt; }
    public Instant getWorkflowStartedAt() { return workflowStartedAt; }
    public void setWorkflowStartedAt(Instant workflowStartedAt) { this.workflowStartedAt = workflowStartedAt; }
    public Instant getFirstSignedAt() { return firstSignedAt; }
    public void setFirstSignedAt(Instant firstSignedAt) { this.firstSignedAt = firstSignedAt; }
    public Instant getSecondSignedAt() { return secondSignedAt; }
    public void setSecondSignedAt(Instant secondSignedAt) { this.secondSignedAt = secondSignedAt; }
    public Instant getIssuedAt() { return issuedAt; }
    public void setIssuedAt(Instant issuedAt) { this.issuedAt = issuedAt; }
    public boolean isDeleted() { return deleted; }
    public void setDeleted(boolean deleted) { this.deleted = deleted; }
    public Long getVersion() { return version; }
    public void setVersion(Long version) { this.version = version; }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }
    public List<CertificateRequestField> getFields() { return fields; }
    public void setFields(List<CertificateRequestField> fields) { this.fields = fields; }
}

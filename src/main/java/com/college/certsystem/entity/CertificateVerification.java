package com.college.certsystem.entity;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "certificate_verification")
public class CertificateVerification {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "issued_certificate_id", nullable = false, unique = true)
    private IssuedCertificate issuedCertificate;

    @Column(name = "certificate_number", nullable = false, unique = true, length = 60)
    private String certificateNumber;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 30)
    private CertificateStatus status;

    @Column(name = "student_name", nullable = false, length = 150)
    private String studentName;

    @Column(name = "registration_number", nullable = false, length = 50)
    private String registrationNumber;

    @Column(name = "course", nullable = false, length = 120)
    private String course;

    @Column(name = "department", nullable = false, length = 120)
    private String department;

    @Column(name = "certificate_type_name", nullable = false, length = 150)
    private String certificateTypeName;

    @Column(name = "college_name", nullable = false, length = 200)
    private String collegeName;

    @Column(name = "issue_date", nullable = false)
    private Instant issueDate;

    @Column(name = "first_signatory_name", nullable = false, length = 150)
    private String firstSignatoryName;

    @Column(name = "first_signatory_designation", nullable = false, length = 150)
    private String firstSignatoryDesignation;

    @Column(name = "second_signatory_name", nullable = false, length = 150)
    private String secondSignatoryName;

    @Column(name = "second_signatory_designation", nullable = false, length = 150)
    private String secondSignatoryDesignation;

    @Column(name = "revoked_at")
    private Instant revokedAt;

    @Column(name = "verification_count", nullable = false)
    private Long verificationCount = 0L;

    @Column(name = "last_verified_at")
    private Instant lastVerifiedAt;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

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
    public IssuedCertificate getIssuedCertificate() { return issuedCertificate; }
    public void setIssuedCertificate(IssuedCertificate issuedCertificate) { this.issuedCertificate = issuedCertificate; }
    public String getCertificateNumber() { return certificateNumber; }
    public void setCertificateNumber(String certificateNumber) { this.certificateNumber = certificateNumber; }
    public CertificateStatus getStatus() { return status; }
    public void setStatus(CertificateStatus status) { this.status = status; }
    public String getStudentName() { return studentName; }
    public void setStudentName(String studentName) { this.studentName = studentName; }
    public String getRegistrationNumber() { return registrationNumber; }
    public void setRegistrationNumber(String registrationNumber) { this.registrationNumber = registrationNumber; }
    public String getCourse() { return course; }
    public void setCourse(String course) { this.course = course; }
    public String getDepartment() { return department; }
    public void setDepartment(String department) { this.department = department; }
    public String getCertificateTypeName() { return certificateTypeName; }
    public void setCertificateTypeName(String certificateTypeName) { this.certificateTypeName = certificateTypeName; }
    public String getCollegeName() { return collegeName; }
    public void setCollegeName(String collegeName) { this.collegeName = collegeName; }
    public Instant getIssueDate() { return issueDate; }
    public void setIssueDate(Instant issueDate) { this.issueDate = issueDate; }
    public String getFirstSignatoryName() { return firstSignatoryName; }
    public void setFirstSignatoryName(String firstSignatoryName) { this.firstSignatoryName = firstSignatoryName; }
    public String getFirstSignatoryDesignation() { return firstSignatoryDesignation; }
    public void setFirstSignatoryDesignation(String firstSignatoryDesignation) { this.firstSignatoryDesignation = firstSignatoryDesignation; }
    public String getSecondSignatoryName() { return secondSignatoryName; }
    public void setSecondSignatoryName(String secondSignatoryName) { this.secondSignatoryName = secondSignatoryName; }
    public String getSecondSignatoryDesignation() { return secondSignatoryDesignation; }
    public void setSecondSignatoryDesignation(String secondSignatoryDesignation) { this.secondSignatoryDesignation = secondSignatoryDesignation; }
    public Instant getRevokedAt() { return revokedAt; }
    public void setRevokedAt(Instant revokedAt) { this.revokedAt = revokedAt; }
    public Long getVerificationCount() { return verificationCount; }
    public void setVerificationCount(Long verificationCount) { this.verificationCount = verificationCount; }
    public Instant getLastVerifiedAt() { return lastVerifiedAt; }
    public void setLastVerifiedAt(Instant lastVerifiedAt) { this.lastVerifiedAt = lastVerifiedAt; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}

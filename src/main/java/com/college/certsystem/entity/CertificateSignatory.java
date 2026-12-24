package com.college.certsystem.entity;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "certificate_signatories",
        uniqueConstraints = @UniqueConstraint(columnNames = {"request_id", "signatory_order"}))
public class CertificateSignatory {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "request_id", nullable = false)
    private CertificateRequest request;

    @Column(name = "signatory_order", nullable = false)
    private Integer signatoryOrder; // 1 or 2

    @Column(name = "signatory_name", nullable = false, length = 150)
    private String signatoryName;

    @Column(name = "designation", nullable = false, length = 150)
    private String designation;

    @Column(name = "email", nullable = false, length = 180)
    private String email;

    @Enumerated(EnumType.STRING)
    @Column(name = "decision", nullable = false, length = 30)
    private SignatureDecision decision = SignatureDecision.PENDING;

    @Column(name = "decision_comments", columnDefinition = "TEXT")
    private String decisionComments;

    @Column(name = "decided_at")
    private Instant decidedAt;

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
    public CertificateRequest getRequest() { return request; }
    public void setRequest(CertificateRequest request) { this.request = request; }
    public Integer getSignatoryOrder() { return signatoryOrder; }
    public void setSignatoryOrder(Integer signatoryOrder) { this.signatoryOrder = signatoryOrder; }
    public String getSignatoryName() { return signatoryName; }
    public void setSignatoryName(String signatoryName) { this.signatoryName = signatoryName; }
    public String getDesignation() { return designation; }
    public void setDesignation(String designation) { this.designation = designation; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public SignatureDecision getDecision() { return decision; }
    public void setDecision(SignatureDecision decision) { this.decision = decision; }
    public String getDecisionComments() { return decisionComments; }
    public void setDecisionComments(String decisionComments) { this.decisionComments = decisionComments; }
    public Instant getDecidedAt() { return decidedAt; }
    public void setDecidedAt(Instant decidedAt) { this.decidedAt = decidedAt; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}

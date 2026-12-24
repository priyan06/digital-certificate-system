package com.college.certsystem.entity;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "signing_tokens")
public class SigningToken {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "request_id", nullable = false)
    private CertificateRequest request;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "signatory_id", nullable = false)
    private CertificateSignatory signatory;

    @Column(name = "token_hash", nullable = false, unique = true, length = 64)
    private String tokenHash;

    @Column(name = "expires_at", nullable = false)
    private Instant expiresAt;

    @Column(name = "used_at")
    private Instant usedAt;

    @Column(name = "invalidated", nullable = false)
    private boolean invalidated = false;

    @Column(name = "invalidated_reason", length = 255)
    private String invalidatedReason;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @PrePersist
    protected void onCreate() {
        this.createdAt = Instant.now();
    }

    public boolean isUsable(Instant now) {
        return !invalidated && usedAt == null && expiresAt.isAfter(now);
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public CertificateRequest getRequest() { return request; }
    public void setRequest(CertificateRequest request) { this.request = request; }
    public CertificateSignatory getSignatory() { return signatory; }
    public void setSignatory(CertificateSignatory signatory) { this.signatory = signatory; }
    public String getTokenHash() { return tokenHash; }
    public void setTokenHash(String tokenHash) { this.tokenHash = tokenHash; }
    public Instant getExpiresAt() { return expiresAt; }
    public void setExpiresAt(Instant expiresAt) { this.expiresAt = expiresAt; }
    public Instant getUsedAt() { return usedAt; }
    public void setUsedAt(Instant usedAt) { this.usedAt = usedAt; }
    public boolean isInvalidated() { return invalidated; }
    public void setInvalidated(boolean invalidated) { this.invalidated = invalidated; }
    public String getInvalidatedReason() { return invalidatedReason; }
    public void setInvalidatedReason(String invalidatedReason) { this.invalidatedReason = invalidatedReason; }
    public Instant getCreatedAt() { return createdAt; }
}

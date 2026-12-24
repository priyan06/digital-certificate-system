package com.college.certsystem.entity;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "certificate_signatures",
        uniqueConstraints = {
                @UniqueConstraint(columnNames = {"signatory_id"}),
                @UniqueConstraint(columnNames = {"request_id", "signatory_order"})
        })
public class CertificateSignature {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "request_id", nullable = false)
    private CertificateRequest request;

    @OneToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "signatory_id", nullable = false, unique = true)
    private CertificateSignatory signatory;

    @Column(name = "signatory_order", nullable = false)
    private Integer signatoryOrder;

    @Column(name = "signatory_name", nullable = false, length = 150)
    private String signatoryName;

    @Column(name = "designation", nullable = false, length = 150)
    private String designation;

    @Column(name = "email", nullable = false, length = 180)
    private String email;

    @Column(name = "signature_image_path", nullable = false, length = 500)
    private String signatureImagePath;

    @Column(name = "signature_sha256", nullable = false, length = 64)
    private String signatureSha256;

    @Column(name = "signed_content_version", nullable = false)
    private Integer signedContentVersion;

    @Column(name = "signed_content_checksum", length = 64)
    private String signedContentChecksum;

    @Column(name = "ip_address", length = 64)
    private String ipAddress;

    @Column(name = "user_agent", length = 500)
    private String userAgent;

    @Column(name = "signed_at", nullable = false)
    private Instant signedAt;

    @PrePersist
    protected void onCreate() {
        if (this.signedAt == null) {
            this.signedAt = Instant.now();
        }
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public CertificateRequest getRequest() { return request; }
    public void setRequest(CertificateRequest request) { this.request = request; }
    public CertificateSignatory getSignatory() { return signatory; }
    public void setSignatory(CertificateSignatory signatory) { this.signatory = signatory; }
    public Integer getSignatoryOrder() { return signatoryOrder; }
    public void setSignatoryOrder(Integer signatoryOrder) { this.signatoryOrder = signatoryOrder; }
    public String getSignatoryName() { return signatoryName; }
    public void setSignatoryName(String signatoryName) { this.signatoryName = signatoryName; }
    public String getDesignation() { return designation; }
    public void setDesignation(String designation) { this.designation = designation; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getSignatureImagePath() { return signatureImagePath; }
    public void setSignatureImagePath(String signatureImagePath) { this.signatureImagePath = signatureImagePath; }
    public String getSignatureSha256() { return signatureSha256; }
    public void setSignatureSha256(String signatureSha256) { this.signatureSha256 = signatureSha256; }
    public Integer getSignedContentVersion() { return signedContentVersion; }
    public void setSignedContentVersion(Integer signedContentVersion) { this.signedContentVersion = signedContentVersion; }
    public String getSignedContentChecksum() { return signedContentChecksum; }
    public void setSignedContentChecksum(String signedContentChecksum) { this.signedContentChecksum = signedContentChecksum; }
    public String getIpAddress() { return ipAddress; }
    public void setIpAddress(String ipAddress) { this.ipAddress = ipAddress; }
    public String getUserAgent() { return userAgent; }
    public void setUserAgent(String userAgent) { this.userAgent = userAgent; }
    public Instant getSignedAt() { return signedAt; }
    public void setSignedAt(Instant signedAt) { this.signedAt = signedAt; }
}

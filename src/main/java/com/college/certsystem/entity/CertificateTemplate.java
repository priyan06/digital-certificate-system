package com.college.certsystem.entity;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "certificate_templates")
public class CertificateTemplate {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "certificate_type_id", nullable = false, unique = true)
    private CertificateType certificateType;

    @Column(name = "template_code", nullable = false, unique = true, length = 60)
    private String templateCode;

    @Column(name = "heading", nullable = false, length = 200)
    private String heading;

    @Column(name = "body_template", nullable = false, columnDefinition = "LONGTEXT")
    private String bodyTemplate;

    @Column(name = "fields_schema_json", nullable = false, columnDefinition = "LONGTEXT")
    private String fieldsSchemaJson;

    @Column(name = "footer_note", length = 500)
    private String footerNote;

    @Column(name = "version", nullable = false)
    private Integer version = 1;

    @Column(name = "immutable", nullable = false)
    private boolean immutable = true;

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
    public CertificateType getCertificateType() { return certificateType; }
    public void setCertificateType(CertificateType certificateType) { this.certificateType = certificateType; }
    public String getTemplateCode() { return templateCode; }
    public void setTemplateCode(String templateCode) { this.templateCode = templateCode; }
    public String getHeading() { return heading; }
    public void setHeading(String heading) { this.heading = heading; }
    public String getBodyTemplate() { return bodyTemplate; }
    public void setBodyTemplate(String bodyTemplate) { this.bodyTemplate = bodyTemplate; }
    public String getFieldsSchemaJson() { return fieldsSchemaJson; }
    public void setFieldsSchemaJson(String fieldsSchemaJson) { this.fieldsSchemaJson = fieldsSchemaJson; }
    public String getFooterNote() { return footerNote; }
    public void setFooterNote(String footerNote) { this.footerNote = footerNote; }
    public Integer getVersion() { return version; }
    public void setVersion(Integer version) { this.version = version; }
    public boolean isImmutable() { return immutable; }
    public void setImmutable(boolean immutable) { this.immutable = immutable; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}

package com.college.certsystem.certificate;

import com.college.certsystem.config.AppProperties;
import com.college.certsystem.entity.*;
import com.college.certsystem.repository.CertificateSignatoryRepository;
import com.college.certsystem.repository.CertificateSignatureRepository;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.util.HtmlUtils;
import org.thymeleaf.TemplateEngine;
import org.thymeleaf.context.Context;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.*;

@Service
public class CertificateRenderService {

    private final TemplateEngine templateEngine;
    private final AppProperties appProperties;
    private final CertificateSignatoryRepository signatoryRepository;
    private final CertificateSignatureRepository signatureRepository;
    private final FileStorageService fileStorageService;
    private final QrCodeService qrCodeService;

    public CertificateRenderService(TemplateEngine templateEngine,
                                    AppProperties appProperties,
                                    CertificateSignatoryRepository signatoryRepository,
                                    CertificateSignatureRepository signatureRepository,
                                    FileStorageService fileStorageService,
                                    QrCodeService qrCodeService) {
        this.templateEngine = templateEngine;
        this.appProperties = appProperties;
        this.signatoryRepository = signatoryRepository;
        this.signatureRepository = signatureRepository;
        this.fileStorageService = fileStorageService;
        this.qrCodeService = qrCodeService;
    }

    /**
     * Renders template body by replacing {{placeholder}} tokens with HTML-escaped student & dynamic field values.
     */
    public String populateBodyTemplate(String bodyTemplate, Student student, Map<String, String> dynamicFields) {
        Map<String, String> values = new HashMap<>();
        values.put("studentName", safe(student.getFullName()));
        values.put("registrationNumber", safe(student.getRegistrationNumber()));
        values.put("course", safe(student.getCourse()));
        values.put("department", safe(student.getDepartment()));
        values.put("academicYear", safe(student.getAcademicYear()));
        values.put("admissionYear", student.getAdmissionYear() == null ? "" : String.valueOf(student.getAdmissionYear()));
        values.put("collegeName", safe(appProperties.getCollege().getName()));
        values.put("collegeAddress", safe(appProperties.getCollege().getAddress()));
        values.put("email", safe(student.getEmail()));

        if (dynamicFields != null) {
            dynamicFields.forEach((k, v) -> values.put(k, v == null ? "" : v.trim()));
        }

        String rendered = bodyTemplate;
        for (Map.Entry<String, String> entry : values.entrySet()) {
            String token = "{{" + entry.getKey() + "}}";
            String escaped = HtmlUtils.htmlEscape(entry.getValue());
            rendered = rendered.replace(token, escaped);
        }
        // Remove any unfilled optional placeholders cleanly
        rendered = rendered.replaceAll("\\{\\{[A-Za-z0-9_]+\\}\\}", "");
        // Strip empty paragraphs if optional field was blank
        rendered = rendered.replaceAll("<p>\\s*</p>", "");
        return rendered;
    }

    public String computeContentChecksum(String heading, String renderedBody, String footerNote) {
        String normalized = (heading == null ? "" : heading.trim())
                + "|" + (renderedBody == null ? "" : renderedBody.trim())
                + "|" + (footerNote == null ? "" : footerNote.trim());
        return FileStorageService.sha256Hex(normalized);
    }

    /**
     * Renders a certificate preview from a template (for catalog browsing / student pre-submission preview).
     */
    public String renderTemplatePreview(CertificateTemplate template, Student student, Map<String, String> dynamicFields) {
        String body = populateBodyTemplate(template.getBodyTemplate(), student, dynamicFields);
        Context ctx = baseContext();
        ctx.setVariable("heading", template.getHeading());
        ctx.setVariable("bodyHtml", sanitizeRichHtml(body));
        ctx.setVariable("footerNote", template.getFooterNote());
        ctx.setVariable("certificateNumber", "PREVIEW-ONLY");
        ctx.setVariable("issueDateFormatted", formatDate(Instant.now()));
        ctx.setVariable("studentName", student.getFullName());
        ctx.setVariable("registrationNumber", student.getRegistrationNumber());
        ctx.setVariable("course", student.getCourse());
        ctx.setVariable("department", student.getDepartment());
        ctx.setVariable("sig1Name", "First Authorized Signatory");
        ctx.setVariable("sig1Designation", "Designation");
        ctx.setVariable("sig1ImageDataUri", null);
        ctx.setVariable("sig2Name", "Second Authorized Signatory");
        ctx.setVariable("sig2Designation", "Designation");
        ctx.setVariable("sig2ImageDataUri", null);
        ctx.setVariable("qrDataUri", null);
        ctx.setVariable("verificationUrl", null);
        ctx.setVariable("isPreview", true);
        return templateEngine.process("certificates/certificate-document", ctx);
    }

    /**
     * Renders a CertificateRequest (preview or final issuance). When issuedCertNumber and qrBytes are provided,
     * embeds the real certificate number, issue date, and QR code. Both preview and final PDF use this exact method.
     */
    public String renderRequestCertificate(CertificateRequest request,
                                           String certificateNumber,
                                           Instant issueDate,
                                           byte[] qrPngBytes,
                                           String verificationUrl,
                                           boolean isPreview) {
        List<CertificateSignatory> signatories = signatoryRepository.findByRequestIdOrderBySignatoryOrderAsc(request.getId());
        List<CertificateSignature> signatures = signatureRepository.findByRequestIdOrderBySignatoryOrderAsc(request.getId());

        CertificateSignatory s1 = signatories.stream().filter(s -> s.getSignatoryOrder() == 1).findFirst().orElse(null);
        CertificateSignatory s2 = signatories.stream().filter(s -> s.getSignatoryOrder() == 2).findFirst().orElse(null);
        CertificateSignature sig1 = signatures.stream().filter(s -> s.getSignatoryOrder() == 1).findFirst().orElse(null);
        CertificateSignature sig2 = signatures.stream().filter(s -> s.getSignatoryOrder() == 2).findFirst().orElse(null);

        Context ctx = baseContext();
        ctx.setVariable("heading", request.getCustomHeading());
        ctx.setVariable("bodyHtml", sanitizeRichHtml(request.getRenderedBody()));
        ctx.setVariable("footerNote", request.getCustomFooterNote());
        ctx.setVariable("certificateNumber", StringUtils.hasText(certificateNumber) ? certificateNumber : request.getRequestNumber() + " (DRAFT)");
        ctx.setVariable("issueDateFormatted", formatDate(issueDate != null ? issueDate : Instant.now()));
        ctx.setVariable("studentName", request.getStudent().getFullName());
        ctx.setVariable("registrationNumber", request.getStudent().getRegistrationNumber());
        ctx.setVariable("course", request.getStudent().getCourse());
        ctx.setVariable("department", request.getStudent().getDepartment());

        ctx.setVariable("sig1Name", s1 != null ? s1.getSignatoryName() : "Pending Assignment");
        ctx.setVariable("sig1Designation", s1 != null ? s1.getDesignation() : "First Signatory");
        ctx.setVariable("sig1ImageDataUri", sig1 != null ? toPngDataUri(fileStorageService.readBytes(sig1.getSignatureImagePath())) : null);

        ctx.setVariable("sig2Name", s2 != null ? s2.getSignatoryName() : "Pending Assignment");
        ctx.setVariable("sig2Designation", s2 != null ? s2.getDesignation() : "Second Signatory");
        ctx.setVariable("sig2ImageDataUri", sig2 != null ? toPngDataUri(fileStorageService.readBytes(sig2.getSignatureImagePath())) : null);

        ctx.setVariable("qrDataUri", qrPngBytes != null ? qrCodeService.toDataUri(qrPngBytes) : null);
        ctx.setVariable("verificationUrl", verificationUrl);
        ctx.setVariable("isPreview", isPreview);

        return templateEngine.process("certificates/certificate-document", ctx);
    }

    /**
     * Minimal allowlist sanitizer ensuring stored certificate HTML stays safe for both preview and OpenHTMLtoPDF XHTML.
     */
    public String sanitizeRichHtml(String html) {
        if (html == null) return "";
        String cleaned = html
                .replaceAll("(?is)<script.*?>.*?</script>", "")
                .replaceAll("(?is)<style.*?>.*?</style>", "")
                .replaceAll("(?is)<iframe.*?>.*?</iframe>", "")
                .replaceAll("(?i)\\son\\w+\\s*=\\s*\"[^\"]*\"", "")
                .replaceAll("(?i)\\son\\w+\\s*=\\s*'[^']*'", "")
                .replaceAll("(?i)javascript:", "");
        // Ensure XHTML self-closing tags for OpenHTMLtoPDF
        cleaned = cleaned.replaceAll("(?i)<br\\s*>", "<br/>");
        cleaned = cleaned.replaceAll("(?i)<hr\\s*>", "<hr/>");
        return cleaned;
    }

    private Context baseContext() {
        Context ctx = new Context();
        ctx.setVariable("collegeName", appProperties.getCollege().getName());
        ctx.setVariable("collegeShortName", appProperties.getCollege().getShortName());
        ctx.setVariable("collegeAddress", appProperties.getCollege().getAddress());
        ctx.setVariable("collegePhone", appProperties.getCollege().getPhone());
        ctx.setVariable("collegeEmail", appProperties.getCollege().getEmail());
        ctx.setVariable("collegeWebsite", appProperties.getCollege().getWebsite());
        ctx.setVariable("collegeAccreditation", appProperties.getCollege().getAccreditation());
        return ctx;
    }

    private String toPngDataUri(byte[] bytes) {
        return "data:image/png;base64," + Base64.getEncoder().encodeToString(bytes);
    }

    private String formatDate(Instant instant) {
        ZoneId zone = ZoneId.of(appProperties.getTimezone());
        return DateTimeFormatter.ofPattern("dd MMMM yyyy").withZone(zone).format(instant);
    }

    private String safe(String v) {
        return v == null ? "" : v;
    }
}

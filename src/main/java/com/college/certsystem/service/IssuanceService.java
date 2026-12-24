package com.college.certsystem.service;

import com.college.certsystem.audit.AuditService;
import com.college.certsystem.certificate.*;
import com.college.certsystem.config.AppProperties;
import com.college.certsystem.dto.Dtos;
import com.college.certsystem.email.NotificationCoordinator;
import com.college.certsystem.entity.*;
import com.college.certsystem.exception.ForbiddenActionException;
import com.college.certsystem.exception.ResourceNotFoundException;
import com.college.certsystem.exception.WorkflowException;
import com.college.certsystem.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

@Service
public class IssuanceService {

    private final CertificateRequestRepository requestRepository;
    private final CertificateSignatoryRepository signatoryRepository;
    private final CertificateSignatureRepository signatureRepository;
    private final IssuedCertificateRepository issuedRepository;
    private final CertificateVerificationRepository verificationRepository;
    private final CertificateNumberGenerator numberGenerator;
    private final QrCodeService qrCodeService;
    private final CertificateRenderService renderService;
    private final PdfGeneratorService pdfGeneratorService;
    private final FileStorageService fileStorageService;
    private final CertificateRequestService requestService;
    private final AuditService auditService;
    private final NotificationCoordinator notifications;
    private final AppProperties appProperties;

    public IssuanceService(CertificateRequestRepository requestRepository,
                           CertificateSignatoryRepository signatoryRepository,
                           CertificateSignatureRepository signatureRepository,
                           IssuedCertificateRepository issuedRepository,
                           CertificateVerificationRepository verificationRepository,
                           CertificateNumberGenerator numberGenerator,
                           QrCodeService qrCodeService,
                           CertificateRenderService renderService,
                           PdfGeneratorService pdfGeneratorService,
                           FileStorageService fileStorageService,
                           CertificateRequestService requestService,
                           AuditService auditService,
                           NotificationCoordinator notifications,
                           AppProperties appProperties) {
        this.requestRepository = requestRepository;
        this.signatoryRepository = signatoryRepository;
        this.signatureRepository = signatureRepository;
        this.issuedRepository = issuedRepository;
        this.verificationRepository = verificationRepository;
        this.numberGenerator = numberGenerator;
        this.qrCodeService = qrCodeService;
        this.renderService = renderService;
        this.pdfGeneratorService = pdfGeneratorService;
        this.fileStorageService = fileStorageService;
        this.requestService = requestService;
        this.auditService = auditService;
        this.notifications = notifications;
        this.appProperties = appProperties;
    }

    @Transactional
    public Dtos.IssuedCertificateDto issueCertificate(Long requestId, String adminEmail, String ip) {
        CertificateRequest req = requestRepository.findByIdForUpdate(requestId)
                .orElseThrow(() -> new ResourceNotFoundException("Certificate request not found"));

        if (req.getStatus() == RequestStatus.ISSUED || issuedRepository.findByRequestId(requestId).isPresent()) {
            throw new WorkflowException("This certificate has already been issued.");
        }
        if (req.getStatus() != RequestStatus.AWAITING_FINAL_ISSUANCE) {
            throw new WorkflowException("Certificate cannot be issued until both staff signatures are approved. Current status: " + req.getStatus());
        }

        List<CertificateSignature> signatures = signatureRepository.findByRequestIdOrderBySignatoryOrderAsc(req.getId());
        if (signatures.size() != 2) {
            throw new WorkflowException("Exactly two approved signatures are mandatory before issuing a certificate.");
        }

        CertificateSignatory s1 = signatoryRepository.findByRequestIdAndSignatoryOrder(req.getId(), 1)
                .orElseThrow(() -> new WorkflowException("First signatory missing."));
        CertificateSignatory s2 = signatoryRepository.findByRequestIdAndSignatoryOrder(req.getId(), 2)
                .orElseThrow(() -> new WorkflowException("Second signatory missing."));
        if (s1.getDecision() != SignatureDecision.APPROVED || s2.getDecision() != SignatureDecision.APPROVED) {
            throw new WorkflowException("Both signatories must have APPROVED the certificate before issuance.");
        }

        String certNumber = numberGenerator.nextCertificateNumber();
        String verificationUrl = appProperties.getBaseUrl() + "/verify?code=" + certNumber;
        Instant issuedAt = Instant.now();

        byte[] qrPng = qrCodeService.generateQrPng(verificationUrl);
        String qrPath = fileStorageService.saveQrPng(certNumber, qrPng);

        String xhtml = renderService.renderRequestCertificate(req, certNumber, issuedAt, qrPng, verificationUrl, false);
        byte[] pdfBytes = pdfGeneratorService.renderHtmlToPdf(xhtml);
        String pdfPath = fileStorageService.saveCertificatePdf(certNumber, pdfBytes);
        String pdfHash = FileStorageService.sha256Hex(pdfBytes);

        IssuedCertificate ic = new IssuedCertificate();
        ic.setCertificateNumber(certNumber);
        ic.setRequest(req);
        ic.setStudent(req.getStudent());
        ic.setCertificateType(req.getCertificateType());
        ic.setPdfFilePath(pdfPath);
        ic.setPdfSha256(pdfHash);
        ic.setQrCodePath(qrPath);
        ic.setVerificationUrl(verificationUrl);
        ic.setStatus(CertificateStatus.ISSUED);
        ic.setIssuedBy(adminEmail);
        ic.setIssuedAt(issuedAt);
        IssuedCertificate saved = issuedRepository.save(ic);

        CertificateVerification v = new CertificateVerification();
        v.setIssuedCertificate(saved);
        v.setCertificateNumber(certNumber);
        v.setStatus(CertificateStatus.ISSUED);
        v.setStudentName(req.getStudent().getFullName());
        v.setRegistrationNumber(req.getStudent().getRegistrationNumber());
        v.setCourse(req.getStudent().getCourse());
        v.setDepartment(req.getStudent().getDepartment());
        v.setCertificateTypeName(req.getCertificateType().getName());
        v.setCollegeName(appProperties.getCollege().getName());
        v.setIssueDate(issuedAt);
        v.setFirstSignatoryName(s1.getSignatoryName());
        v.setFirstSignatoryDesignation(s1.getDesignation());
        v.setSecondSignatoryName(s2.getSignatoryName());
        v.setSecondSignatoryDesignation(s2.getDesignation());
        verificationRepository.save(v);

        req.setStatus(RequestStatus.ISSUED);
        req.setIssuedAt(issuedAt);
        req.setContentLocked(true);
        requestRepository.save(req);

        auditService.recordRequestTransition(req, "CERTIFICATE_ISSUED", RequestStatus.AWAITING_FINAL_ISSUANCE,
                RequestStatus.ISSUED, adminEmail, UserRole.ADMIN.name(),
                "Issued certificate " + certNumber, null, ip);

        notifications.notifyCertificateIssued(req, saved);
        return requestService.toIssuedDto(saved);
    }

    @Transactional
    public Dtos.IssuedCertificateDto revokeCertificate(Long issuedId, String reason, String adminEmail, String ip) {
        IssuedCertificate ic = issuedRepository.findById(issuedId)
                .orElseThrow(() -> new ResourceNotFoundException("Issued certificate not found"));
        if (ic.getStatus() == CertificateStatus.REVOKED) {
            throw new WorkflowException("This certificate is already revoked.");
        }

        Instant now = Instant.now();
        ic.setStatus(CertificateStatus.REVOKED);
        ic.setRevokedAt(now);
        ic.setRevokedBy(adminEmail);
        ic.setRevocationReason(reason.trim());
        IssuedCertificate saved = issuedRepository.save(ic);

        verificationRepository.findByIssuedCertificateId(saved.getId()).ifPresent(v -> {
            v.setStatus(CertificateStatus.REVOKED);
            v.setRevokedAt(now);
            verificationRepository.save(v);
        });

        auditService.logAction(saved.getRequest().getRequestNumber(), "CERTIFICATE_REVOKED",
                "ISSUED_CERTIFICATE", String.valueOf(saved.getId()),
                CertificateStatus.ISSUED.name(), CertificateStatus.REVOKED.name(),
                adminEmail, UserRole.ADMIN.name(), ip, "Revoked certificate " + saved.getCertificateNumber(), reason.trim());

        notifications.notifyCertificateRevoked(saved, reason.trim());
        return requestService.toIssuedDto(saved);
    }

    public List<Dtos.IssuedCertificateDto> listAllIssued() {
        return issuedRepository.findAllByOrderByIssuedAtDesc().stream()
                .map(requestService::toIssuedDto)
                .toList();
    }

    public List<Dtos.IssuedCertificateDto> listStudentIssued(Long studentId) {
        return issuedRepository.findByStudentIdOrderByIssuedAtDesc(studentId).stream()
                .map(requestService::toIssuedDto)
                .toList();
    }

    public record PdfDownload(String fileName, byte[] content) {}

    public PdfDownload downloadPdf(Long issuedId, Long studentIdOrNull) {
        IssuedCertificate ic = issuedRepository.findById(issuedId)
                .orElseThrow(() -> new ResourceNotFoundException("Issued certificate not found"));
        if (studentIdOrNull != null && !ic.getStudent().getId().equals(studentIdOrNull)) {
            throw new ForbiddenActionException("You can only download your own certificates.");
        }
        byte[] pdf = fileStorageService.readBytes(ic.getPdfFilePath());
        return new PdfDownload(ic.getCertificateNumber() + ".pdf", pdf);
    }
}

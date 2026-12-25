package com.college.certsystem.signature;

import com.college.certsystem.audit.AuditService;
import com.college.certsystem.certificate.CertificateRenderService;
import com.college.certsystem.certificate.FileStorageService;
import com.college.certsystem.config.AppProperties;
import com.college.certsystem.dto.Dtos;
import com.college.certsystem.email.NotificationCoordinator;
import com.college.certsystem.entity.*;
import com.college.certsystem.exception.ApiException;
import com.college.certsystem.exception.WorkflowException;
import com.college.certsystem.repository.CertificateRequestRepository;
import com.college.certsystem.repository.CertificateSignatoryRepository;
import com.college.certsystem.repository.CertificateSignatureRepository;
import com.college.certsystem.repository.SigningTokenRepository;
import com.college.certsystem.service.ChatService;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.time.Instant;
import java.util.Base64;
import java.util.Map;

@Service
public class SignatureService {

    private static final int MAX_SIGNATURE_BYTES = 2 * 1024 * 1024; // 2 MB

    private final TokenService tokenService;
    private final SigningTokenRepository tokenRepository;
    private final CertificateRequestRepository requestRepository;
    private final CertificateSignatoryRepository signatoryRepository;
    private final CertificateSignatureRepository signatureRepository;
    private final FileStorageService fileStorageService;
    private final CertificateRenderService renderService;
    private final AuditService auditService;
    private final ChatService chatService;
    private final NotificationCoordinator notifications;
    private final AppProperties appProperties;

    public SignatureService(TokenService tokenService,
                            SigningTokenRepository tokenRepository,
                            CertificateRequestRepository requestRepository,
                            CertificateSignatoryRepository signatoryRepository,
                            CertificateSignatureRepository signatureRepository,
                            FileStorageService fileStorageService,
                            CertificateRenderService renderService,
                            AuditService auditService,
                            ChatService chatService,
                            NotificationCoordinator notifications,
                            AppProperties appProperties) {
        this.tokenService = tokenService;
        this.tokenRepository = tokenRepository;
        this.requestRepository = requestRepository;
        this.signatoryRepository = signatoryRepository;
        this.signatureRepository = signatureRepository;
        this.fileStorageService = fileStorageService;
        this.renderService = renderService;
        this.auditService = auditService;
        this.chatService = chatService;
        this.notifications = notifications;
        this.appProperties = appProperties;
    }

    public Dtos.SigningContextDto loadSigningContext(String rawToken) {
        SigningToken token = tokenService.findByRawToken(rawToken).orElse(null);
        if (token == null) {
            return invalidContext("Invalid signing link. Please verify the URL from your email.");
        }
        String invalidity = checkTokenUsable(token);
        if (invalidity != null) {
            return invalidContext(invalidity);
        }

        CertificateRequest req = token.getRequest();
        CertificateSignatory sig = token.getSignatory();
        String previewHtml = renderService.renderRequestCertificate(req, null, null, null, null, true);

        return new Dtos.SigningContextDto(
                true, null,
                req.getRequestNumber(),
                req.getCertificateType().getName(),
                req.getStudent().getFullName(),
                req.getStudent().getRegistrationNumber(),
                req.getStudent().getCourse(),
                req.getStudent().getDepartment(),
                sig.getSignatoryOrder(),
                sig.getSignatoryName(),
                sig.getDesignation(),
                appProperties.getCollege().getName(),
                appProperties.getCollege().getAddress(),
                previewHtml,
                token.getExpiresAt()
        );
    }

    @Transactional
    public Map<String, Object> approve(String rawToken, Dtos.SigningApproveRequest body, String ip, String userAgent) {
        SigningToken token = tokenService.findByRawTokenForUpdate(rawToken)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Invalid signing link."));
        String invalidity = checkTokenUsable(token);
        if (invalidity != null) {
            throw new WorkflowException(invalidity);
        }

        CertificateRequest req = requestRepository.findByIdForUpdate(token.getRequest().getId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Certificate request not found."));
        CertificateSignatory sig = token.getSignatory();

        if (signatureRepository.existsBySignatoryId(sig.getId())) {
            throw new WorkflowException("This signature has already been submitted and cannot be duplicated.");
        }

        // Strict sequential validation
        int order = sig.getSignatoryOrder();
        if (order == 1 && req.getStatus() != RequestStatus.AWAITING_FIRST_SIGNATURE) {
            throw new WorkflowException("This request is not awaiting the first signature.");
        }
        if (order == 2) {
            if (req.getStatus() != RequestStatus.AWAITING_SECOND_SIGNATURE) {
                throw new WorkflowException("Second signature cannot be submitted before the first signature is approved.");
            }
            if (signatureRepository.findByRequestIdAndSignatoryOrder(req.getId(), 1).isEmpty()) {
                throw new WorkflowException("First signature record is missing. Cannot proceed.");
            }
        }

        byte[] pngBytes = decodeSignaturePng(body.signatureImageBase64());
        String savedPath = fileStorageService.saveSignaturePng(req.getRequestNumber(), order, pngBytes);
        String pngHash = FileStorageService.sha256Hex(pngBytes);

        Instant now = Instant.now();

        CertificateSignature signature = new CertificateSignature();
        signature.setRequest(req);
        signature.setSignatory(sig);
        signature.setSignatoryOrder(order);
        signature.setSignatoryName(sig.getSignatoryName());
        signature.setDesignation(sig.getDesignation());
        signature.setEmail(sig.getEmail());
        signature.setSignatureImagePath(savedPath);
        signature.setSignatureSha256(pngHash);
        signature.setSignedContentVersion(req.getContentVersion());
        signature.setSignedContentChecksum(req.getContentChecksum());
        signature.setIpAddress(ip);
        signature.setUserAgent(truncate(userAgent, 500));
        signature.setSignedAt(now);
        signatureRepository.save(signature);

        sig.setDecision(SignatureDecision.APPROVED);
        sig.setDecisionComments(body.comments() == null ? null : body.comments().trim());
        sig.setDecidedAt(now);
        signatoryRepository.save(sig);

        // Consume single-use token
        token.setUsedAt(now);
        tokenRepository.save(token);

        RequestStatus prev = req.getStatus();
        if (order == 1) {
            // Lock certificate content & signatories permanently once first staff signs
            req.setContentLocked(true);
            req.setFirstSignedAt(now);
            req.setStatus(RequestStatus.AWAITING_SECOND_SIGNATURE);
            requestRepository.save(req);

            auditService.recordRequestTransition(req, "FIRST_SIGNATURE_APPROVED", prev,
                    RequestStatus.AWAITING_SECOND_SIGNATURE, sig.getSignatoryName(),
                    UserRole.SIGNATURE_STAFF.name(),
                    "Approved and signed by " + sig.getSignatoryName() + " (" + sig.getDesignation() + "). Content version locked.",
                    null, ip);

            notifications.notifySignatureApproved(req, sig);

            // ONLY NOW send email to second signatory
            CertificateSignatory second = signatoryRepository.findByRequestIdAndSignatoryOrder(req.getId(), 2)
                    .orElseThrow(() -> new WorkflowException("Second signatory is not configured."));
            TokenService.IssuedToken secondToken = tokenService.issueToken(req, second);
            notifications.notifySigningRequest(req, second, secondToken.rawToken());

            return Map.of(
                    "status", "APPROVED",
                    "message", "Thank you! Your signature has been recorded and the request has been forwarded to the second signatory."
            );
        } else {
            req.setSecondSignedAt(now);
            req.setStatus(RequestStatus.AWAITING_FINAL_ISSUANCE);
            requestRepository.save(req);

            auditService.recordRequestTransition(req, "SECOND_SIGNATURE_APPROVED", prev,
                    RequestStatus.AWAITING_FINAL_ISSUANCE, sig.getSignatoryName(),
                    UserRole.SIGNATURE_STAFF.name(),
                    "Approved and signed by " + sig.getSignatoryName() + " (" + sig.getDesignation() + "). Ready for final issuance.",
                    null, ip);

            notifications.notifySignatureApproved(req, sig);

            return Map.of(
                    "status", "APPROVED",
                    "message", "Thank you! Your signature has been recorded. Both signatures are complete and the certificate is ready for issuance."
            );
        }
    }

    @Transactional
    public Map<String, Object> reject(String rawToken, Dtos.SigningRejectRequest body, String ip) {
        SigningToken token = tokenService.findByRawTokenForUpdate(rawToken)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Invalid signing link."));
        String invalidity = checkTokenUsable(token);
        if (invalidity != null) {
            throw new WorkflowException(invalidity);
        }

        CertificateRequest req = requestRepository.findByIdForUpdate(token.getRequest().getId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Certificate request not found."));
        CertificateSignatory sig = token.getSignatory();
        int order = sig.getSignatoryOrder();
        String reason = body.reason().trim();

        Instant now = Instant.now();
        sig.setDecision(SignatureDecision.REJECTED);
        sig.setDecisionComments(reason);
        sig.setDecidedAt(now);
        signatoryRepository.save(sig);

        token.setUsedAt(now);
        tokenRepository.save(token);
        // Invalidate ALL remaining unused signing tokens immediately
        tokenService.invalidateUnusedTokens(req.getId(), "Request rejected by signatory " + order);

        RequestStatus prev = req.getStatus();
        RequestStatus newStatus = order == 1
                ? RequestStatus.REJECTED_BY_FIRST_SIGNATORY
                : RequestStatus.REJECTED_BY_SECOND_SIGNATORY;

        String roleLabel = sig.getSignatoryName() + " (" + sig.getDesignation() + " - Signatory " + order + ")";
        req.setStatus(newStatus);
        req.setRejectionReason(reason);
        req.setRejectedByName(sig.getSignatoryName());
        req.setRejectedByRole(UserRole.SIGNATURE_STAFF.name());
        req.setRejectedAt(now);
        requestRepository.save(req);

        // Add rejection reason to request communication history (becomes read-only)
        chatService.addSystemMessage(req, sig.getSignatoryName() + " (" + sig.getDesignation() + ")",
                sig.getEmail(), UserRole.SIGNATURE_STAFF,
                "Certificate rejected by Signatory " + order + ". Reason: " + reason);

        auditService.recordRequestTransition(req,
                order == 1 ? "FIRST_SIGNATURE_REJECTED" : "SECOND_SIGNATURE_REJECTED",
                prev, newStatus, sig.getSignatoryName(), UserRole.SIGNATURE_STAFF.name(),
                "Workflow stopped immediately; all unused signing links invalidated.", reason, ip);

        notifications.notifyRequestRejected(req, roleLabel, reason);

        return Map.of(
                "status", "REJECTED",
                "message", "The certificate request has been rejected and the workflow has been stopped."
        );
    }

    private String checkTokenUsable(SigningToken token) {
        if (token.isInvalidated()) {
            return "This signing link is no longer valid (" + (token.getInvalidatedReason() != null ? token.getInvalidatedReason() : "invalidated") + ").";
        }
        if (token.getUsedAt() != null) {
            return "This signing link has already been used. Duplicate submissions are not permitted.";
        }
        if (!token.getExpiresAt().isAfter(Instant.now())) {
            return "This signing link has expired. Please contact the college administrator.";
        }
        CertificateRequest req = token.getRequest();
        if (req.getStatus().isRejected() || req.getStatus() == RequestStatus.CANCELLED || req.getStatus() == RequestStatus.ISSUED) {
            return "This certificate request is already closed.";
        }
        return null;
    }

    private byte[] decodeSignaturePng(String base64Input) {
        if (base64Input == null || base64Input.isBlank()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Signature image is required.");
        }
        String payload = base64Input.trim();
        if (!payload.startsWith("data:image/png;base64,")) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Signature must be a valid PNG image.");
        }
        String rawB64 = payload.substring("data:image/png;base64,".length());
        byte[] bytes;
        try {
            bytes = Base64.getDecoder().decode(rawB64);
        } catch (IllegalArgumentException e) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Invalid base64 signature data.");
        }
        if (bytes.length < 50 || bytes.length > MAX_SIGNATURE_BYTES) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Signature image size must be between 50 bytes and 2 MB.");
        }
        // Verify full 8-byte PNG signature: 89 50 4E 47 0D 0A 1A 0A
        byte[] pngMagic = new byte[]{(byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A};
        for (int i = 0; i < pngMagic.length; i++) {
            if (bytes[i] != pngMagic[i]) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "Signature file is not a valid PNG image.");
            }
        }
        // Verify actual image content via ImageIO (not just header/MIME)
        try {
            BufferedImage img = ImageIO.read(new ByteArrayInputStream(bytes));
            if (img == null || img.getWidth() < 10 || img.getHeight() < 10 || img.getWidth() > 4000 || img.getHeight() > 4000) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "Invalid PNG image dimensions. Please provide a clear signature PNG.");
            }
        } catch (ApiException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Unable to decode PNG signature image.");
        }
        return bytes;
    }

    private Dtos.SigningContextDto invalidContext(String reason) {
        return new Dtos.SigningContextDto(false, reason, null, null, null, null, null, null,
                null, null, null, appProperties.getCollege().getName(), appProperties.getCollege().getAddress(), null, null);
    }

    private String truncate(String v, int max) {
        if (v == null) return null;
        return v.length() <= max ? v : v.substring(0, max);
    }
}

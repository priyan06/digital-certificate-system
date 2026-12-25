package com.college.certsystem.service;

import com.college.certsystem.audit.AuditService;
import com.college.certsystem.certificate.CertificateNumberGenerator;
import com.college.certsystem.certificate.CertificateRenderService;
import com.college.certsystem.certificate.QrCodeService;
import com.college.certsystem.certificate.FileStorageService;
import com.college.certsystem.dto.Dtos;
import com.college.certsystem.email.NotificationCoordinator;
import com.college.certsystem.entity.*;
import com.college.certsystem.exception.ApiException;
import com.college.certsystem.exception.ForbiddenActionException;
import com.college.certsystem.exception.ResourceNotFoundException;
import com.college.certsystem.exception.WorkflowException;
import com.college.certsystem.repository.*;
import com.college.certsystem.signature.TokenService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.Instant;
import java.util.*;

@Service
public class CertificateRequestService {

    private final CertificateRequestRepository requestRepository;
    private final CertificateTypeRepository typeRepository;
    private final CertificateTemplateRepository templateRepository;
    private final CertificateRequestFieldRepository fieldRepository;
    private final CertificateSignatoryRepository signatoryRepository;
    private final CertificateSignatureRepository signatureRepository;
    private final RequestStatusHistoryRepository historyRepository;
    private final IssuedCertificateRepository issuedCertificateRepository;
    private final StudentService studentService;
    private final CertificateNumberGenerator numberGenerator;
    private final CertificateRenderService renderService;
    private final FileStorageService fileStorageService;
    private final QrCodeService qrCodeService;
    private final TokenService tokenService;
    private final AuditService auditService;
    private final ChatService chatService;
    private final NotificationCoordinator notifications;
    private final ObjectMapper objectMapper;

    public CertificateRequestService(CertificateRequestRepository requestRepository,
                                     CertificateTypeRepository typeRepository,
                                     CertificateTemplateRepository templateRepository,
                                     CertificateRequestFieldRepository fieldRepository,
                                     CertificateSignatoryRepository signatoryRepository,
                                     CertificateSignatureRepository signatureRepository,
                                     RequestStatusHistoryRepository historyRepository,
                                     IssuedCertificateRepository issuedCertificateRepository,
                                     StudentService studentService,
                                     CertificateNumberGenerator numberGenerator,
                                     CertificateRenderService renderService,
                                     FileStorageService fileStorageService,
                                     QrCodeService qrCodeService,
                                     TokenService tokenService,
                                     AuditService auditService,
                                     ChatService chatService,
                                     NotificationCoordinator notifications,
                                     ObjectMapper objectMapper) {
        this.requestRepository = requestRepository;
        this.typeRepository = typeRepository;
        this.templateRepository = templateRepository;
        this.fieldRepository = fieldRepository;
        this.signatoryRepository = signatoryRepository;
        this.signatureRepository = signatureRepository;
        this.historyRepository = historyRepository;
        this.issuedCertificateRepository = issuedCertificateRepository;
        this.studentService = studentService;
        this.numberGenerator = numberGenerator;
        this.renderService = renderService;
        this.fileStorageService = fileStorageService;
        this.qrCodeService = qrCodeService;
        this.tokenService = tokenService;
        this.auditService = auditService;
        this.chatService = chatService;
        this.notifications = notifications;
        this.objectMapper = objectMapper;
    }

    public List<Dtos.CertificateTypeTemplateDto> listTemplates() {
        return templateRepository.findAllByOrderByCertificateTypeDisplayOrderAsc().stream()
                .map(t -> {
                    CertificateType ct = t.getCertificateType();
                    return new Dtos.CertificateTypeTemplateDto(
                            ct.getId(), t.getId(), ct.getCode(), ct.getName(),
                            ct.getShortDescription(), ct.getCategory(), ct.getDisplayOrder(),
                            t.getHeading(), t.getBodyTemplate(), t.getFieldsSchemaJson(),
                            t.getFooterNote(), t.isImmutable()
                    );
                })
                .toList();
    }

    public String previewTemplateForStudent(Long studentId, Dtos.TemplatePreviewRequest req) {
        Student student = studentService.getEntity(studentId);
        CertificateTemplate tpl = templateRepository.findByCertificateTypeId(req.certificateTypeId())
                .orElseThrow(() -> new ResourceNotFoundException("Certificate template not found"));
        return renderService.renderTemplatePreview(tpl, student, req.fields());
    }

    public String previewTemplateForAdmin(Long typeId) {
        CertificateTemplate tpl = templateRepository.findByCertificateTypeId(typeId)
                .orElseThrow(() -> new ResourceNotFoundException("Certificate template not found"));
        Student sample = new Student();
        sample.setFullName("[Student Name]");
        sample.setRegistrationNumber("[REG-NO]");
        sample.setCourse("[Course]");
        sample.setDepartment("[Department]");
        sample.setAcademicYear("[Academic Year]");
        sample.setAdmissionYear(2024);
        return renderService.renderTemplatePreview(tpl, sample, Map.of());
    }

    @Transactional
    public Dtos.CertificateRequestDetailDto submitRequest(Long studentId, Dtos.SubmitCertificateRequest req, String ip) {
        Student student = studentService.getEntity(studentId);
        CertificateType type = typeRepository.findById(req.certificateTypeId())
                .orElseThrow(() -> new ResourceNotFoundException("Certificate type not found"));
        CertificateTemplate tpl = templateRepository.findByCertificateTypeId(type.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Certificate template not found"));

        Map<String, String> submittedFields = req.fields() == null ? new LinkedHashMap<>() : new LinkedHashMap<>(req.fields());
        List<Dtos.FieldValueDto> validatedFields = validateAndCollectFields(tpl.getFieldsSchemaJson(), submittedFields);

        String renderedBody = renderService.populateBodyTemplate(tpl.getBodyTemplate(), student, submittedFields);
        String checksum = renderService.computeContentChecksum(tpl.getHeading(), renderedBody, tpl.getFooterNote());

        CertificateRequest cr = new CertificateRequest();
        cr.setRequestNumber(numberGenerator.nextRequestNumber());
        cr.setStudent(student);
        cr.setCertificateType(type);
        cr.setCertificateTemplate(tpl);
        cr.setStatus(RequestStatus.SUBMITTED);
        cr.setCustomHeading(tpl.getHeading());
        cr.setRenderedBody(renderedBody);
        cr.setCustomFooterNote(tpl.getFooterNote());
        cr.setContentLocked(false);
        cr.setContentVersion(1);
        cr.setContentChecksum(checksum);

        CertificateRequest saved = requestRepository.save(cr);

        for (Dtos.FieldValueDto fv : validatedFields) {
            CertificateRequestField entity = new CertificateRequestField();
            entity.setRequest(saved);
            entity.setFieldKey(fv.key());
            entity.setFieldLabel(fv.label());
            entity.setFieldValue(fv.value());
            fieldRepository.save(entity);
        }

        auditService.recordRequestTransition(saved, "REQUEST_SUBMITTED", null, RequestStatus.SUBMITTED,
                student.getFullName(), UserRole.STUDENT.name(),
                "Submitted request for " + type.getName(), null, ip);

        notifications.notifyRequestSubmitted(saved);
        return getDetail(saved.getId());
    }

    @Transactional
    public Dtos.CertificateRequestDetailDto startAdminReview(Long requestId, String adminEmail, String ip) {
        CertificateRequest cr = requestRepository.findByIdForUpdate(requestId)
                .orElseThrow(() -> new ResourceNotFoundException("Certificate request not found"));
        if (cr.getStatus().isRejected() || cr.getStatus() == RequestStatus.ISSUED) {
            throw new WorkflowException("Cannot review a request in status " + cr.getStatus());
        }
        if (cr.getStatus() == RequestStatus.SUBMITTED) {
            cr.setStatus(RequestStatus.UNDER_REVIEW);
            cr.setReviewedBy(adminEmail);
            cr.setReviewedAt(Instant.now());
            requestRepository.save(cr);
            auditService.recordRequestTransition(cr, "ADMIN_REVIEW_STARTED", RequestStatus.SUBMITTED,
                    RequestStatus.UNDER_REVIEW, adminEmail, UserRole.ADMIN.name(),
                    "Administrator started reviewing the request", null, ip);
            notifications.notifyRequestReviewed(cr);
        }
        return getDetail(cr.getId());
    }

    @Transactional
    public Dtos.CertificateRequestDetailDto updateReviewAndSignatories(Long requestId, Dtos.AdminReviewUpdateRequest req,
                                                                       String adminEmail, String ip) {
        CertificateRequest cr = requestRepository.findByIdForUpdate(requestId)
                .orElseThrow(() -> new ResourceNotFoundException("Certificate request not found"));

        if (cr.getStatus().isRejected() || cr.getStatus() == RequestStatus.ISSUED) {
            throw new WorkflowException("Cannot modify a closed request.");
        }
        if (cr.getStatus() == RequestStatus.SUBMITTED) {
            throw new WorkflowException("Please click Review first before editing content or assigning signatories.");
        }
        // Version locking: once first signature is completed, content & signatories are permanently locked
        if (cr.isContentLocked() || signatureRepository.countByRequestId(cr.getId()) > 0) {
            throw new WorkflowException("Certificate content and signatories are locked after signing has started.");
        }

        String sanitizedBody = renderService.sanitizeRichHtml(req.renderedBody());
        cr.setCustomHeading(req.customHeading().trim());
        cr.setRenderedBody(sanitizedBody);
        cr.setCustomFooterNote(req.customFooterNote() == null ? null : req.customFooterNote().trim());
        cr.setAdminComments(req.adminComments());
        cr.setContentVersion(cr.getContentVersion() + 1);
        cr.setContentChecksum(renderService.computeContentChecksum(cr.getCustomHeading(), sanitizedBody, cr.getCustomFooterNote()));
        requestRepository.save(cr);

        if (req.firstSignatory() != null) {
            upsertSignatory(cr, 1, req.firstSignatory());
        }
        if (req.secondSignatory() != null) {
            if (req.firstSignatory() != null &&
                    req.firstSignatory().email().trim().equalsIgnoreCase(req.secondSignatory().email().trim())) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "First and second signatories must be separate assignments (use different email addresses).");
            }
            upsertSignatory(cr, 2, req.secondSignatory());
        }

        auditService.logAction(cr.getRequestNumber(), "REQUEST_CONTENT_UPDATED", "CERTIFICATE_REQUEST",
                String.valueOf(cr.getId()), cr.getStatus().name(), cr.getStatus().name(),
                adminEmail, UserRole.ADMIN.name(), ip, "Updated request-specific content / signatories (v" + cr.getContentVersion() + ")", null);

        return getDetail(cr.getId());
    }

    @Transactional
    public Dtos.CertificateRequestDetailDto startSigningWorkflow(Long requestId, Dtos.StartWorkflowRequest req,
                                                                 String adminEmail, String ip) {
        CertificateRequest cr = requestRepository.findByIdForUpdate(requestId)
                .orElseThrow(() -> new ResourceNotFoundException("Certificate request not found"));

        if (cr.getStatus() != RequestStatus.UNDER_REVIEW) {
            throw new WorkflowException("Signing workflow can only start after the request is UNDER_REVIEW. Current status: " + cr.getStatus());
        }
        if (req.firstSignatory().email().trim().equalsIgnoreCase(req.secondSignatory().email().trim())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "First and second signatories must have different email addresses.");
        }

        CertificateSignatory s1 = upsertSignatory(cr, 1, req.firstSignatory());
        upsertSignatory(cr, 2, req.secondSignatory());

        RequestStatus prev = cr.getStatus();
        cr.setStatus(RequestStatus.AWAITING_FIRST_SIGNATURE);
        cr.setWorkflowStartedAt(Instant.now());
        if (StringUtils.hasText(req.adminComments())) {
            cr.setAdminComments(req.adminComments().trim());
        }
        // Recompute checksum right before signing begins
        cr.setContentChecksum(renderService.computeContentChecksum(cr.getCustomHeading(), cr.getRenderedBody(), cr.getCustomFooterNote()));
        requestRepository.save(cr);

        // Invalidate any prior unused tokens just in case
        tokenService.invalidateUnusedTokens(cr.getId(), "Superseded by new workflow start");

        // Issue token and email ONLY to the FIRST signatory
        TokenService.IssuedToken issued = tokenService.issueToken(cr, s1);
        auditService.recordRequestTransition(cr, "SIGNING_WORKFLOW_STARTED", prev, RequestStatus.AWAITING_FIRST_SIGNATURE,
                adminEmail, UserRole.ADMIN.name(),
                "Workflow started. First signing link sent to " + s1.getSignatoryName() + " (" + s1.getEmail() + ")", null, ip);

        notifications.notifySigningRequest(cr, s1, issued.rawToken());
        return getDetail(cr.getId());
    }

    @Transactional
    public Dtos.CertificateRequestDetailDto rejectByAdmin(Long requestId, String reason, String adminEmail, String ip) {
        CertificateRequest cr = requestRepository.findByIdForUpdate(requestId)
                .orElseThrow(() -> new ResourceNotFoundException("Certificate request not found"));
        if (cr.getStatus().isTerminal()) {
            throw new WorkflowException("Request is already closed with status " + cr.getStatus());
        }

        RequestStatus prev = cr.getStatus();
        cr.setStatus(RequestStatus.REJECTED_BY_ADMIN);
        cr.setRejectionReason(reason.trim());
        cr.setRejectedByName("Administrator");
        cr.setRejectedByRole(UserRole.ADMIN.name());
        cr.setRejectedAt(Instant.now());
        requestRepository.save(cr);

        tokenService.invalidateUnusedTokens(cr.getId(), "Rejected by Administrator");
        chatService.addSystemMessage(cr, "Administrator", adminEmail, UserRole.ADMIN,
                "Request Rejected. Reason: " + reason.trim());

        auditService.recordRequestTransition(cr, "REJECTED_BY_ADMIN", prev, RequestStatus.REJECTED_BY_ADMIN,
                adminEmail, UserRole.ADMIN.name(), "Rejected by administrator", reason.trim(), ip);

        notifications.notifyRequestRejected(cr, "Administrator", reason.trim());
        return getDetail(cr.getId());
    }

    @Transactional
    public Dtos.CertificateRequestDetailDto cancelSigningCycle(Long requestId, String reason, String adminEmail, String ip) {
        CertificateRequest cr = requestRepository.findByIdForUpdate(requestId)
                .orElseThrow(() -> new ResourceNotFoundException("Certificate request not found"));
        if (cr.getStatus() != RequestStatus.AWAITING_FIRST_SIGNATURE
                && cr.getStatus() != RequestStatus.AWAITING_SECOND_SIGNATURE
                && cr.getStatus() != RequestStatus.AWAITING_FINAL_ISSUANCE) {
            throw new WorkflowException("No active signing cycle to cancel.");
        }

        RequestStatus prev = cr.getStatus();
        tokenService.invalidateUnusedTokens(cr.getId(), "Signing cycle cancelled by administrator: " + reason);
        cr.setStatus(RequestStatus.CANCELLED);
        cr.setRejectionReason(reason.trim());
        requestRepository.save(cr);

        auditService.recordRequestTransition(cr, "SIGNING_CYCLE_CANCELLED", prev, RequestStatus.CANCELLED,
                adminEmail, UserRole.ADMIN.name(), "Signing cycle cancelled; student must submit a new request for changes.", reason.trim(), ip);
        return getDetail(cr.getId());
    }

    public Page<Dtos.CertificateRequestSummaryDto> searchRequests(String search, RequestStatus status, Long typeId,
                                                                  Long studentId, Instant fromDate, Instant toDate,
                                                                  Pageable pageable) {
        return requestRepository.searchRequests(search, status, typeId, studentId, fromDate, toDate, pageable)
                .map(this::toSummary);
    }

    public List<Dtos.CertificateRequestSummaryDto> getStudentRequests(Long studentId) {
        return requestRepository.findByStudentIdAndDeletedFalseOrderByCreatedAtDesc(studentId).stream()
                .map(this::toSummary)
                .toList();
    }

    public Dtos.CertificateRequestDetailDto getDetailForStudent(Long requestId, Long studentId) {
        CertificateRequest cr = requestRepository.findByIdAndDeletedFalse(requestId)
                .orElseThrow(() -> new ResourceNotFoundException("Certificate request not found"));
        if (!cr.getStudent().getId().equals(studentId)) {
            throw new ForbiddenActionException("You are not allowed to access another student's request.");
        }
        return buildDetail(cr);
    }

    public Dtos.CertificateRequestDetailDto getDetail(Long requestId) {
        CertificateRequest cr = requestRepository.findByIdAndDeletedFalse(requestId)
                .orElseThrow(() -> new ResourceNotFoundException("Certificate request not found"));
        return buildDetail(cr);
    }

    public String previewRequestCertificate(Long requestId, Long studentIdOrNull) {
        CertificateRequest cr = requestRepository.findByIdAndDeletedFalse(requestId)
                .orElseThrow(() -> new ResourceNotFoundException("Certificate request not found"));
        if (studentIdOrNull != null && !cr.getStudent().getId().equals(studentIdOrNull)) {
            throw new ForbiddenActionException("Access denied");
        }
        Optional<IssuedCertificate> issued = issuedCertificateRepository.findByRequestId(cr.getId());
        if (issued.isPresent()) {
            IssuedCertificate ic = issued.get();
            byte[] qr = fileStorageService.readBytes(ic.getQrCodePath());
            return renderService.renderRequestCertificate(cr, ic.getCertificateNumber(), ic.getIssuedAt(),
                    qr, ic.getVerificationUrl(), false);
        }
        return renderService.renderRequestCertificate(cr, null, null, null, null, true);
    }

    public Dtos.CertificateRequestSummaryDto toSummary(CertificateRequest cr) {
        return new Dtos.CertificateRequestSummaryDto(
                cr.getId(), cr.getRequestNumber(), cr.getStudent().getId(),
                cr.getStudent().getFullName(), cr.getStudent().getRegistrationNumber(),
                cr.getCertificateType().getId(), cr.getCertificateType().getName(),
                cr.getStatus().name(), cr.getCreatedAt(), cr.getIssuedAt(), cr.isContentLocked()
        );
    }

    private Dtos.CertificateRequestDetailDto buildDetail(CertificateRequest cr) {
        List<Dtos.FieldValueDto> fields = fieldRepository.findByRequestIdOrderByIdAsc(cr.getId()).stream()
                .map(f -> new Dtos.FieldValueDto(f.getFieldKey(), f.getFieldLabel(), f.getFieldValue()))
                .toList();

        List<Dtos.SignatoryDto> signatories = signatoryRepository.findByRequestIdOrderBySignatoryOrderAsc(cr.getId()).stream()
                .map(s -> new Dtos.SignatoryDto(
                        s.getId(), s.getSignatoryOrder(), s.getSignatoryName(),
                        s.getDesignation(), s.getEmail(), s.getDecision().name(),
                        s.getDecisionComments(), s.getDecidedAt(),
                        signatureRepository.existsBySignatoryId(s.getId())
                )).toList();

        List<Dtos.HistoryItemDto> timeline = historyRepository.findByRequestIdOrderByCreatedAtAsc(cr.getId()).stream()
                .map(h -> new Dtos.HistoryItemDto(
                        h.getId(), h.getActionName(), h.getPreviousStatus(), h.getNewStatus(),
                        h.getPerformedBy(), h.getPerformedRole(), h.getComments(),
                        h.getRejectionReason(), h.getCreatedAt()
                )).toList();

        List<Dtos.ChatMessageDto> messages = chatService.getMessages(cr.getId());

        Dtos.IssuedCertificateDto issuedDto = issuedCertificateRepository.findByRequestId(cr.getId())
                .map(this::toIssuedDto)
                .orElse(null);

        boolean rejected = cr.getStatus().isRejected();
        boolean readOnly = cr.getStatus().isTerminal();
        return new Dtos.CertificateRequestDetailDto(
                cr.getId(), cr.getRequestNumber(), cr.getStatus().name(), rejected, readOnly,
                cr.isContentLocked(), cr.getContentVersion(),
                studentService.toDto(cr.getStudent()),
                cr.getCertificateType().getId(), cr.getCertificateType().getName(), cr.getCertificateType().getCode(),
                cr.getCustomHeading(), cr.getRenderedBody(), cr.getCustomFooterNote(),
                cr.getAdminComments(), cr.getRejectionReason(), cr.getRejectedByName(),
                cr.getRejectedByRole(), cr.getRejectedAt(),
                cr.getCreatedAt(), cr.getReviewedAt(), cr.getWorkflowStartedAt(),
                cr.getFirstSignedAt(), cr.getSecondSignedAt(), cr.getIssuedAt(),
                fields, signatories, timeline, messages, issuedDto
        );
    }

    public Dtos.IssuedCertificateDto toIssuedDto(IssuedCertificate ic) {
        List<CertificateSignatory> sigs = signatoryRepository.findByRequestIdOrderBySignatoryOrderAsc(ic.getRequest().getId());
        CertificateSignatory s1 = sigs.stream().filter(s -> s.getSignatoryOrder() == 1).findFirst().orElse(null);
        CertificateSignatory s2 = sigs.stream().filter(s -> s.getSignatoryOrder() == 2).findFirst().orElse(null);
        String qrDataUri = null;
        try {
            qrDataUri = qrCodeService.toDataUri(fileStorageService.readBytes(ic.getQrCodePath()));
        } catch (Exception ignored) {}

        return new Dtos.IssuedCertificateDto(
                ic.getId(), ic.getCertificateNumber(), ic.getRequest().getId(), ic.getRequest().getRequestNumber(),
                ic.getStudent().getFullName(), ic.getStudent().getRegistrationNumber(),
                ic.getStudent().getCourse(), ic.getStudent().getDepartment(),
                ic.getCertificateType().getName(), ic.getStatus().name(), ic.getVerificationUrl(),
                ic.getIssuedAt(), ic.getRevokedAt(), ic.getRevokedBy(), ic.getRevocationReason(),
                s1 != null ? s1.getSignatoryName() : "", s1 != null ? s1.getDesignation() : "",
                s2 != null ? s2.getSignatoryName() : "", s2 != null ? s2.getDesignation() : "",
                qrDataUri
        );
    }

    private CertificateSignatory upsertSignatory(CertificateRequest cr, int order, Dtos.SignatoryInput input) {
        CertificateSignatory sig = signatoryRepository.findByRequestIdAndSignatoryOrder(cr.getId(), order)
                .orElseGet(() -> {
                    CertificateSignatory s = new CertificateSignatory();
                    s.setRequest(cr);
                    s.setSignatoryOrder(order);
                    s.setDecision(SignatureDecision.PENDING);
                    return s;
                });
        sig.setSignatoryName(input.name().trim());
        sig.setDesignation(input.designation().trim());
        sig.setEmail(input.email().trim().toLowerCase());
        sig.setDecision(SignatureDecision.PENDING);
        sig.setDecisionComments(null);
        sig.setDecidedAt(null);
        return signatoryRepository.save(sig);
    }

    private List<Dtos.FieldValueDto> validateAndCollectFields(String schemaJson, Map<String, String> values) {
        List<Dtos.FieldValueDto> result = new ArrayList<>();
        try {
            JsonNode arr = objectMapper.readTree(schemaJson);
            if (arr != null && arr.isArray()) {
                for (JsonNode node : arr) {
                    String key = node.path("key").asText();
                    String label = node.path("label").asText(key);
                    boolean required = node.path("required").asBoolean(false);
                    String val = values.getOrDefault(key, "");
                    val = val == null ? "" : val.trim();
                    if (required && val.isEmpty()) {
                        throw new ApiException(HttpStatus.BAD_REQUEST, "Required field is missing: " + label);
                    }
                    result.add(new Dtos.FieldValueDto(key, label, val));
                }
            }
        } catch (ApiException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "Invalid certificate template field schema.");
        }
        return result;
    }
}

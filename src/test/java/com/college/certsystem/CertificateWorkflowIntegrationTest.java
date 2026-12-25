package com.college.certsystem;

import com.college.certsystem.dto.Dtos;
import com.college.certsystem.entity.*;
import com.college.certsystem.exception.ApiException;
import com.college.certsystem.exception.ForbiddenActionException;
import com.college.certsystem.exception.WorkflowException;
import com.college.certsystem.repository.*;
import com.college.certsystem.service.*;
import com.college.certsystem.signature.SignatureService;
import com.college.certsystem.signature.TokenService;
import com.college.certsystem.verification.VerificationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Base64;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
class CertificateWorkflowIntegrationTest {

    // Real 40x20 transparent PNG for signature pad & upload tests
    private static final String SAMPLE_PNG = createValidTestPng();

    private static String createValidTestPng() {
        try {
            var img = new java.awt.image.BufferedImage(40, 20, java.awt.image.BufferedImage.TYPE_INT_ARGB);
            var g = img.createGraphics();
            g.setColor(java.awt.Color.BLUE);
            g.drawLine(4, 10, 36, 10);
            g.dispose();
            var baos = new java.io.ByteArrayOutputStream();
            javax.imageio.ImageIO.write(img, "png", baos);
            return "data:image/png;base64," + Base64.getEncoder().encodeToString(baos.toByteArray());
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    @Autowired private CertificateTypeRepository typeRepository;
    @Autowired private CertificateTemplateRepository templateRepository;
    @Autowired private StudentService studentService;
    @Autowired private CertificateRequestService requestService;
    @Autowired private SignatureService signatureService;
    @Autowired private TokenService tokenService;
    @Autowired private SigningTokenRepository tokenRepository;
    @Autowired private CertificateSignatoryRepository signatoryRepository;
    @Autowired private IssuanceService issuanceService;
    @Autowired private VerificationService verificationService;
    @Autowired private ChatService chatService;
    @Autowired private AdminDashboardService dashboardService;

    private CertificateType bonafideType;
    private Dtos.StudentResponse student1;
    private Dtos.StudentResponse student2;

    @BeforeEach
    void setUp() {
        bonafideType = typeRepository.findByCode("BONAFIDE").orElseGet(() -> {
            CertificateType t = new CertificateType();
            t.setCode("BONAFIDE");
            t.setName("Bonafide Certificate");
            t.setShortDescription("Bonafide certificate");
            t.setCategory("General");
            t.setDisplayOrder(1);
            t = typeRepository.save(t);

            CertificateTemplate tpl = new CertificateTemplate();
            tpl.setCertificateType(t);
            tpl.setTemplateCode("TPL_BONAFIDE");
            tpl.setHeading("BONAFIDE CERTIFICATE");
            tpl.setBodyTemplate("<p>Certifies {{studentName}} ({{registrationNumber}}) for {{purpose}}.</p>");
            tpl.setFieldsSchemaJson("[{\"key\":\"purpose\",\"label\":\"Purpose\",\"type\":\"text\",\"required\":true}]");
            tpl.setFooterNote("Valid for stated purpose.");
            templateRepository.save(tpl);
            return t;
        });

        String suffix = String.valueOf(System.nanoTime());
        student1 = studentService.createStudent(new Dtos.CreateStudentRequest(
                "REG" + suffix.substring(suffix.length() - 6) + "A",
                "Alice Kumar", "alice." + suffix + "@college.edu", "9876543210",
                "Computer Applications", "MCA", "2nd Year", 2024, "TempPass@123"
        ), "admin@test.edu", "127.0.0.1");

        student2 = studentService.createStudent(new Dtos.CreateStudentRequest(
                "REG" + suffix.substring(suffix.length() - 6) + "B",
                "Bob Raj", "bob." + suffix + "@college.edu", "9876543211",
                "Computer Applications", "MCA", "2nd Year", 2024, "TempPass@123"
        ), "admin@test.edu", "127.0.0.1");
    }

    @Test
    void fullTwoSignatureIssuanceAndRevocationWorkflow() {
        // 1. Student submits request
        Dtos.CertificateRequestDetailDto req = requestService.submitRequest(
                student1.id(),
                new Dtos.SubmitCertificateRequest(bonafideType.getId(), Map.of("purpose", "Passport")),
                "127.0.0.1");
        assertEquals("SUBMITTED", req.status());

        // 2. Admin reviews and starts signing workflow
        requestService.startAdminReview(req.id(), "admin@test.edu", "127.0.0.1");
        Dtos.SignatoryInput s1 = new Dtos.SignatoryInput("Dr. First", "HOD", "sig1@college.edu");
        Dtos.SignatoryInput s2 = new Dtos.SignatoryInput("Dr. Second", "Principal", "sig2@college.edu");
        Dtos.CertificateRequestDetailDto started = requestService.startSigningWorkflow(
                req.id(), new Dtos.StartWorkflowRequest(s1, s2, "Looks good"), "admin@test.edu", "127.0.0.1");
        assertEquals("AWAITING_FIRST_SIGNATURE", started.status());

        // Cannot issue before signatures
        assertThrows(WorkflowException.class, () -> issuanceService.issueCertificate(req.id(), "admin@test.edu", "127.0.0.1"));

        // Issue fresh known tokens to drive signatory 1 & 2 deterministically in test
        CertificateSignatory sig1Entity = signatoryRepository.findByRequestIdAndSignatoryOrder(req.id(), 1).orElseThrow();
        TokenService.IssuedToken t1 = tokenService.issueToken(
                requestRepositoryRef(req.id()), sig1Entity);

        // 3. First signatory approves -> locks content & moves to AWAITING_SECOND_SIGNATURE
        signatureService.approve(t1.rawToken(), new Dtos.SigningApproveRequest(SAMPLE_PNG, "OK"), "127.0.0.1", "JUnit");
        assertEquals("AWAITING_SECOND_SIGNATURE", requestService.getDetail(req.id()).status());
        assertTrue(requestService.getDetail(req.id()).contentLocked());

        // Duplicate signing attempt blocked
        assertThrows(WorkflowException.class, () ->
                signatureService.approve(t1.rawToken(), new Dtos.SigningApproveRequest(SAMPLE_PNG, "Dup"), "127.0.0.1", "JUnit"));

        // Content edit after first signature blocked (version locking)
        assertThrows(WorkflowException.class, () ->
                requestService.updateReviewAndSignatories(req.id(),
                        new Dtos.AdminReviewUpdateRequest("TAMPERED", "<p>Tampered</p>", "", "", s1, s2),
                        "admin@test.edu", "127.0.0.1"));

        // 4. Second signatory approves
        CertificateSignatory sig2Entity = signatoryRepository.findByRequestIdAndSignatoryOrder(req.id(), 2).orElseThrow();
        TokenService.IssuedToken t2 = tokenService.issueToken(requestRepositoryRef(req.id()), sig2Entity);
        signatureService.approve(t2.rawToken(), new Dtos.SigningApproveRequest(SAMPLE_PNG, "Approved"), "127.0.0.1", "JUnit");
        assertEquals("AWAITING_FINAL_ISSUANCE", requestService.getDetail(req.id()).status());

        // 5. Admin issues certificate (generates PDF + QR + verification snapshot)
        Dtos.IssuedCertificateDto issued = issuanceService.issueCertificate(req.id(), "admin@test.edu", "127.0.0.1");
        assertNotNull(issued.certificateNumber());
        assertEquals("ISSUED", issued.status());
        assertTrue(requestService.getDetail(req.id()).readOnly());

        // Communication locked for ISSUED requests (both Admin and Student)
        assertThrows(WorkflowException.class, () ->
                chatService.postAdminMessage(req.id(), "Admin", "admin@test.edu", "Late comment"));
        assertThrows(WorkflowException.class, () ->
                chatService.postStudentMessage(req.id(), student1.id(), "Late reply"));

        // Public verification returns VALID
        Dtos.VerificationResponse valid = verificationService.verify(issued.certificateNumber());
        assertEquals("VALID", valid.verificationStatus());
        assertEquals(student1.fullName(), valid.studentName());

        // PDF downloads cleanly
        IssuanceService.PdfDownload dl = issuanceService.downloadPdf(issued.id(), student1.id());
        assertTrue(dl.content().length > 100);

        // 6. Revoke certificate -> public verification immediately returns REVOKED
        issuanceService.revokeCertificate(issued.id(), "Issued in error", "admin@test.edu", "127.0.0.1");
        Dtos.VerificationResponse revoked = verificationService.verify(issued.certificateNumber());
        assertEquals("REVOKED", revoked.verificationStatus());

        // Invalid certificate number
        assertEquals("INVALID CERTIFICATE", verificationService.verify("DOES-NOT-EXIST").verificationStatus());

        // Dashboard reflects real DB stats
        Dtos.AdminDashboardDto dash = dashboardService.getAdminDashboard();
        assertTrue(dash.totalStudents() >= 2);
        assertTrue(dash.totalRequests() >= 1);
    }

    @Test
    void firstSignatoryRejectionStopsWorkflowAndMakesChatReadOnly() {
        Dtos.CertificateRequestDetailDto req = requestService.submitRequest(
                student1.id(),
                new Dtos.SubmitCertificateRequest(bonafideType.getId(), Map.of("purpose", "Loan")),
                "127.0.0.1");
        requestService.startAdminReview(req.id(), "admin@test.edu", "127.0.0.1");
        requestService.startSigningWorkflow(req.id(),
                new Dtos.StartWorkflowRequest(
                        new Dtos.SignatoryInput("S1", "HOD", "s1@college.edu"),
                        new Dtos.SignatoryInput("S2", "Dean", "s2@college.edu"),
                        null),
                "admin@test.edu", "127.0.0.1");

        CertificateSignatory s1 = signatoryRepository.findByRequestIdAndSignatoryOrder(req.id(), 1).orElseThrow();
        TokenService.IssuedToken t1 = tokenService.issueToken(requestRepositoryRef(req.id()), s1);

        signatureService.reject(t1.rawToken(), new Dtos.SigningRejectRequest("Attendance shortage"), "127.0.0.1");
        Dtos.CertificateRequestDetailDto after = requestService.getDetail(req.id());
        assertEquals("REJECTED_BY_FIRST_SIGNATORY", after.status());
        assertTrue(after.readOnly());

        // Student cannot reply on rejected request
        assertThrows(WorkflowException.class, () ->
                chatService.postStudentMessage(req.id(), student1.id(), "Please reconsider"));

        // Admin cannot issue rejected request
        assertThrows(WorkflowException.class, () ->
                issuanceService.issueCertificate(req.id(), "admin@test.edu", "127.0.0.1"));
    }

    @Test
    void studentCannotAccessAnotherStudentsRequest() {
        Dtos.CertificateRequestDetailDto req = requestService.submitRequest(
                student1.id(),
                new Dtos.SubmitCertificateRequest(bonafideType.getId(), Map.of("purpose", "Visa")),
                "127.0.0.1");
        assertThrows(ForbiddenActionException.class, () ->
                requestService.getDetailForStudent(req.id(), student2.id()));
    }

    @Test
    void expiredAndInvalidTokensAreRejected() {
        Dtos.CertificateRequestDetailDto req = requestService.submitRequest(
                student1.id(),
                new Dtos.SubmitCertificateRequest(bonafideType.getId(), Map.of("purpose", "Bank")),
                "127.0.0.1");
        requestService.startAdminReview(req.id(), "admin@test.edu", "127.0.0.1");
        requestService.startSigningWorkflow(req.id(),
                new Dtos.StartWorkflowRequest(
                        new Dtos.SignatoryInput("S1", "HOD", "s1x@college.edu"),
                        new Dtos.SignatoryInput("S2", "Dean", "s2x@college.edu"),
                        null),
                "admin@test.edu", "127.0.0.1");

        // Invalid token
        assertFalse(signatureService.loadSigningContext("invalid-token-xyz").valid());

        // Expired token
        CertificateSignatory s1 = signatoryRepository.findByRequestIdAndSignatoryOrder(req.id(), 1).orElseThrow();
        TokenService.IssuedToken expired = tokenService.issueToken(requestRepositoryRef(req.id()), s1);
        SigningToken entity = expired.entity();
        entity.setExpiresAt(Instant.now().minus(1, ChronoUnit.HOURS));
        tokenRepository.save(entity);

        assertFalse(signatureService.loadSigningContext(expired.rawToken()).valid());
        assertThrows(WorkflowException.class, () ->
                signatureService.approve(expired.rawToken(), new Dtos.SigningApproveRequest(SAMPLE_PNG, ""), "127.0.0.1", "JUnit"));
    }

    @Test
    void invalidOrFakePngSignatureIsRejected() {
        Dtos.CertificateRequestDetailDto req = requestService.submitRequest(
                student1.id(),
                new Dtos.SubmitCertificateRequest(bonafideType.getId(), Map.of("purpose", "Audit")),
                "127.0.0.1");
        requestService.startAdminReview(req.id(), "admin@test.edu", "127.0.0.1");
        requestService.startSigningWorkflow(req.id(),
                new Dtos.StartWorkflowRequest(
                        new Dtos.SignatoryInput("S1", "HOD", "s1p@college.edu"),
                        new Dtos.SignatoryInput("S2", "Dean", "s2p@college.edu"),
                        null),
                "admin@test.edu", "127.0.0.1");

        CertificateSignatory s1 = signatoryRepository.findByRequestIdAndSignatoryOrder(req.id(), 1).orElseThrow();
        TokenService.IssuedToken t1 = tokenService.issueToken(requestRepositoryRef(req.id()), s1);

        // Non-PNG JPEG prefix
        assertThrows(ApiException.class, () ->
                signatureService.approve(t1.rawToken(), new Dtos.SigningApproveRequest("data:image/jpeg;base64,/9j/4AAQ", ""), "127.0.0.1", "JUnit"));

        // Fake PNG magic header followed by garbage bytes
        byte[] fakePng = new byte[150];
        fakePng[0] = (byte) 0x89; fakePng[1] = 0x50; fakePng[2] = 0x4E; fakePng[3] = 0x47;
        fakePng[4] = 0x0D; fakePng[5] = 0x0A; fakePng[6] = 0x1A; fakePng[7] = 0x0A;
        String fakeDataUrl = "data:image/png;base64," + Base64.getEncoder().encodeToString(fakePng);
        assertThrows(ApiException.class, () ->
                signatureService.approve(t1.rawToken(), new Dtos.SigningApproveRequest(fakeDataUrl, ""), "127.0.0.1", "JUnit"));
    }

    @Autowired private CertificateRequestRepository rawRequestRepo;
    private CertificateRequest requestRepositoryRef(Long id) {
        return rawRequestRepo.findById(id).orElseThrow();
    }
}

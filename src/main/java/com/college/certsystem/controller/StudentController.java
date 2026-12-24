package com.college.certsystem.controller;

import com.college.certsystem.dto.Dtos;
import com.college.certsystem.security.SecurityUtils;
import com.college.certsystem.service.*;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/student")
public class StudentController {

    private final AdminDashboardService dashboardService;
    private final StudentService studentService;
    private final CertificateRequestService requestService;
    private final ChatService chatService;
    private final IssuanceService issuanceService;

    public StudentController(AdminDashboardService dashboardService,
                             StudentService studentService,
                             CertificateRequestService requestService,
                             ChatService chatService,
                             IssuanceService issuanceService) {
        this.dashboardService = dashboardService;
        this.studentService = studentService;
        this.requestService = requestService;
        this.chatService = chatService;
        this.issuanceService = issuanceService;
    }

    @GetMapping("/dashboard")
    public Dtos.StudentDashboardDto dashboard() {
        return dashboardService.getStudentDashboard(SecurityUtils.requireStudentId());
    }

    @GetMapping("/profile")
    public Dtos.StudentResponse getProfile() {
        return studentService.getStudent(SecurityUtils.requireStudentId());
    }

    @PutMapping("/profile")
    public Dtos.StudentResponse updateProfile(@Valid @RequestBody Dtos.UpdateStudentProfileRequest req) {
        return studentService.updateOwnProfile(SecurityUtils.requireStudentId(), req);
    }

    @GetMapping("/templates")
    public List<Dtos.CertificateTypeTemplateDto> catalog() {
        return requestService.listTemplates();
    }

    @PostMapping(value = "/templates/preview", produces = MediaType.TEXT_HTML_VALUE)
    public ResponseEntity<String> previewTemplate(@Valid @RequestBody Dtos.TemplatePreviewRequest req) {
        return ResponseEntity.ok(requestService.previewTemplateForStudent(SecurityUtils.requireStudentId(), req));
    }

    @PostMapping("/requests")
    public ResponseEntity<Dtos.CertificateRequestDetailDto> submit(@Valid @RequestBody Dtos.SubmitCertificateRequest req,
                                                                   HttpServletRequest http) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(requestService.submitRequest(SecurityUtils.requireStudentId(), req, http.getRemoteAddr()));
    }

    @GetMapping("/requests")
    public List<Dtos.CertificateRequestSummaryDto> myRequests() {
        return requestService.getStudentRequests(SecurityUtils.requireStudentId());
    }

    @GetMapping("/requests/{id}")
    public Dtos.CertificateRequestDetailDto requestDetail(@PathVariable Long id) {
        return requestService.getDetailForStudent(id, SecurityUtils.requireStudentId());
    }

    @GetMapping(value = "/requests/{id}/preview", produces = MediaType.TEXT_HTML_VALUE)
    public ResponseEntity<String> previewRequest(@PathVariable Long id) {
        return ResponseEntity.ok(requestService.previewRequestCertificate(id, SecurityUtils.requireStudentId()));
    }

    @PostMapping("/requests/{id}/messages")
    public Dtos.ChatMessageDto sendMessage(@PathVariable Long id,
                                           @Valid @RequestBody Dtos.ChatMessageRequest req) {
        return chatService.postStudentMessage(id, SecurityUtils.requireStudentId(), req.message());
    }

    @GetMapping("/certificates")
    public List<Dtos.IssuedCertificateDto> myCertificates() {
        return issuanceService.listStudentIssued(SecurityUtils.requireStudentId());
    }

    @GetMapping("/certificates/{issuedId}/download")
    public ResponseEntity<byte[]> downloadCertificate(@PathVariable Long issuedId) {
        IssuanceService.PdfDownload dl = issuanceService.downloadPdf(issuedId, SecurityUtils.requireStudentId());
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment().filename(dl.fileName()).build().toString())
                .body(dl.content());
    }
}

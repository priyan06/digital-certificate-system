package com.college.certsystem.controller;

import com.college.certsystem.dto.Dtos;
import com.college.certsystem.entity.RequestStatus;
import com.college.certsystem.security.AuthUserPrincipal;
import com.college.certsystem.security.SecurityUtils;
import com.college.certsystem.service.CertificateRequestService;
import com.college.certsystem.service.ChatService;
import com.college.certsystem.service.IssuanceService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;

@RestController
@RequestMapping("/api/admin/requests")
public class AdminRequestController {

    private final CertificateRequestService requestService;
    private final ChatService chatService;
    private final IssuanceService issuanceService;

    public AdminRequestController(CertificateRequestService requestService,
                                  ChatService chatService,
                                  IssuanceService issuanceService) {
        this.requestService = requestService;
        this.chatService = chatService;
        this.issuanceService = issuanceService;
    }

    @GetMapping
    public Page<Dtos.CertificateRequestSummaryDto> list(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) RequestStatus status,
            @RequestParam(required = false) Long certificateTypeId,
            @RequestParam(required = false) Long studentId,
            @RequestParam(required = false) String fromDate,
            @RequestParam(required = false) String toDate,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "15") int size) {
        Instant from = (fromDate != null && !fromDate.isBlank())
                ? LocalDate.parse(fromDate).atStartOfDay(ZoneOffset.UTC).toInstant() : null;
        Instant to = (toDate != null && !toDate.isBlank())
                ? LocalDate.parse(toDate).plusDays(1).atStartOfDay(ZoneOffset.UTC).toInstant() : null;
        return requestService.searchRequests(search, status, certificateTypeId, studentId, from, to,
                PageRequest.of(page, Math.min(size, 100), Sort.by("createdAt").descending()));
    }

    @GetMapping("/{id}")
    public Dtos.CertificateRequestDetailDto detail(@PathVariable Long id) {
        return requestService.getDetail(id);
    }

    @PostMapping("/{id}/review")
    public Dtos.CertificateRequestDetailDto startReview(@PathVariable Long id, HttpServletRequest http) {
        return requestService.startAdminReview(id, SecurityUtils.getCurrentUser().getEmail(), http.getRemoteAddr());
    }

    @PutMapping("/{id}/content")
    public Dtos.CertificateRequestDetailDto updateContent(@PathVariable Long id,
                                                          @Valid @RequestBody Dtos.AdminReviewUpdateRequest req,
                                                          HttpServletRequest http) {
        return requestService.updateReviewAndSignatories(id, req, SecurityUtils.getCurrentUser().getEmail(), http.getRemoteAddr());
    }

    @PostMapping("/{id}/start-workflow")
    public Dtos.CertificateRequestDetailDto startWorkflow(@PathVariable Long id,
                                                          @Valid @RequestBody Dtos.StartWorkflowRequest req,
                                                          HttpServletRequest http) {
        return requestService.startSigningWorkflow(id, req, SecurityUtils.getCurrentUser().getEmail(), http.getRemoteAddr());
    }

    @PostMapping("/{id}/reject")
    public Dtos.CertificateRequestDetailDto reject(@PathVariable Long id,
                                                   @Valid @RequestBody Dtos.RejectRequest req,
                                                   HttpServletRequest http) {
        return requestService.rejectByAdmin(id, req.reason(), SecurityUtils.getCurrentUser().getEmail(), http.getRemoteAddr());
    }

    @PostMapping("/{id}/cancel-cycle")
    public Dtos.CertificateRequestDetailDto cancelCycle(@PathVariable Long id,
                                                        @Valid @RequestBody Dtos.RejectRequest req,
                                                        HttpServletRequest http) {
        return requestService.cancelSigningCycle(id, req.reason(), SecurityUtils.getCurrentUser().getEmail(), http.getRemoteAddr());
    }

    @PostMapping("/{id}/issue")
    public Dtos.IssuedCertificateDto issue(@PathVariable Long id, HttpServletRequest http) {
        return issuanceService.issueCertificate(id, SecurityUtils.getCurrentUser().getEmail(), http.getRemoteAddr());
    }

    @GetMapping(value = "/{id}/preview", produces = MediaType.TEXT_HTML_VALUE)
    public ResponseEntity<String> preview(@PathVariable Long id) {
        return ResponseEntity.ok(requestService.previewRequestCertificate(id, null));
    }

    @PostMapping("/{id}/messages")
    public Dtos.ChatMessageDto sendMessage(@PathVariable Long id,
                                           @Valid @RequestBody Dtos.ChatMessageRequest req) {
        AuthUserPrincipal p = SecurityUtils.getCurrentUser();
        return chatService.postAdminMessage(id, p.getFullName(), p.getEmail(), req.message());
    }
}

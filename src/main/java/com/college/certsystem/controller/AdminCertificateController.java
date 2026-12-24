package com.college.certsystem.controller;

import com.college.certsystem.dto.Dtos;
import com.college.certsystem.security.SecurityUtils;
import com.college.certsystem.service.IssuanceService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/admin/certificates")
public class AdminCertificateController {

    private final IssuanceService issuanceService;

    public AdminCertificateController(IssuanceService issuanceService) {
        this.issuanceService = issuanceService;
    }

    @GetMapping
    public List<Dtos.IssuedCertificateDto> listIssued() {
        return issuanceService.listAllIssued();
    }

    @PostMapping("/{issuedId}/revoke")
    public Dtos.IssuedCertificateDto revoke(@PathVariable Long issuedId,
                                            @Valid @RequestBody Dtos.RevokeCertificateRequest req,
                                            HttpServletRequest http) {
        return issuanceService.revokeCertificate(issuedId, req.reason(), SecurityUtils.getCurrentUser().getEmail(), http.getRemoteAddr());
    }

    @GetMapping("/{issuedId}/download")
    public ResponseEntity<byte[]> download(@PathVariable Long issuedId) {
        IssuanceService.PdfDownload dl = issuanceService.downloadPdf(issuedId, null);
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment().filename(dl.fileName()).build().toString())
                .body(dl.content());
    }
}

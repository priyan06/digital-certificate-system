package com.college.certsystem.controller;

import com.college.certsystem.dto.Dtos;
import com.college.certsystem.service.CertificateRequestService;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * Read-only access to the 15 predefined certificate templates.
 * No POST/PUT/DELETE endpoints exist so predefined templates remain strictly immutable.
 */
@RestController
@RequestMapping("/api/admin/templates")
public class AdminTemplateController {

    private final CertificateRequestService requestService;

    public AdminTemplateController(CertificateRequestService requestService) {
        this.requestService = requestService;
    }

    @GetMapping
    public List<Dtos.CertificateTypeTemplateDto> listAll() {
        return requestService.listTemplates();
    }

    @GetMapping(value = "/{typeId}/preview", produces = MediaType.TEXT_HTML_VALUE)
    public ResponseEntity<String> preview(@PathVariable Long typeId) {
        return ResponseEntity.ok(requestService.previewTemplateForAdmin(typeId));
    }
}

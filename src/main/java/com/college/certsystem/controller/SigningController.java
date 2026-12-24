package com.college.certsystem.controller;

import com.college.certsystem.dto.Dtos;
import com.college.certsystem.signature.SignatureService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * Standalone, token-gated endpoints for Signature Staff (no application account or login required).
 */
@RestController
@RequestMapping("/api/signing")
public class SigningController {

    private final SignatureService signatureService;

    public SigningController(SignatureService signatureService) {
        this.signatureService = signatureService;
    }

    @GetMapping("/{token}")
    public Dtos.SigningContextDto getContext(@PathVariable String token) {
        return signatureService.loadSigningContext(token);
    }

    @PostMapping("/{token}/approve")
    public Map<String, Object> approve(@PathVariable String token,
                                       @Valid @RequestBody Dtos.SigningApproveRequest req,
                                       HttpServletRequest http) {
        return signatureService.approve(token, req, http.getRemoteAddr(), http.getHeader("User-Agent"));
    }

    @PostMapping("/{token}/reject")
    public Map<String, Object> reject(@PathVariable String token,
                                      @Valid @RequestBody Dtos.SigningRejectRequest req,
                                      HttpServletRequest http) {
        return signatureService.reject(token, req, http.getRemoteAddr());
    }
}

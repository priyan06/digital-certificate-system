package com.college.certsystem.controller;

import com.college.certsystem.dto.Dtos;
import com.college.certsystem.verification.VerificationService;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/public/verify")
public class VerificationController {

    private final VerificationService verificationService;

    public VerificationController(VerificationService verificationService) {
        this.verificationService = verificationService;
    }

    @GetMapping("/{certificateNumber}")
    public Dtos.VerificationResponse verify(@PathVariable String certificateNumber) {
        return verificationService.verify(certificateNumber);
    }

    @GetMapping
    public Dtos.VerificationResponse verifyByQuery(@RequestParam String code) {
        return verificationService.verify(code);
    }
}

package com.college.certsystem.controller;

import com.college.certsystem.dto.Dtos;
import com.college.certsystem.entity.CertificateStatus;
import com.college.certsystem.entity.RequestStatus;
import com.college.certsystem.repository.CertificateRequestRepository;
import com.college.certsystem.repository.CertificateTypeRepository;
import com.college.certsystem.repository.IssuedCertificateRepository;
import com.college.certsystem.verification.VerificationService;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/public")
public class VerificationController {

    private static final List<RequestStatus> IN_REVIEW_STATUSES = List.of(
            RequestStatus.SUBMITTED,
            RequestStatus.UNDER_REVIEW,
            RequestStatus.AWAITING_FIRST_SIGNATURE,
            RequestStatus.AWAITING_SECOND_SIGNATURE,
            RequestStatus.AWAITING_FINAL_ISSUANCE
    );

    private final VerificationService verificationService;
    private final CertificateTypeRepository typeRepository;
    private final CertificateRequestRepository requestRepository;
    private final IssuedCertificateRepository issuedRepository;

    public VerificationController(VerificationService verificationService,
                                  CertificateTypeRepository typeRepository,
                                  CertificateRequestRepository requestRepository,
                                  IssuedCertificateRepository issuedRepository) {
        this.verificationService = verificationService;
        this.typeRepository = typeRepository;
        this.requestRepository = requestRepository;
        this.issuedRepository = issuedRepository;
    }

    @GetMapping("/verify/{certificateNumber}")
    public Dtos.VerificationResponse verify(@PathVariable String certificateNumber) {
        return verificationService.verify(certificateNumber);
    }

    @GetMapping("/verify")
    public Dtos.VerificationResponse verifyByQuery(@RequestParam String code) {
        return verificationService.verify(code);
    }

    @GetMapping("/stats")
    public Map<String, Long> publicStats() {
        return Map.of(
                "certificateTypesAvailable", typeRepository.findByActiveTrueOrderByDisplayOrderAsc().stream().count(),
                "totalApplicationsReceived", requestRepository.countByDeletedFalse(),
                "applicationsUnderReview", requestRepository.countByStatusInAndDeletedFalse(IN_REVIEW_STATUSES),
                "certificatesIssued", issuedRepository.countByStatus(CertificateStatus.ISSUED)
        );
    }
}

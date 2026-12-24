package com.college.certsystem.verification;

import com.college.certsystem.dto.Dtos;
import com.college.certsystem.entity.CertificateStatus;
import com.college.certsystem.entity.CertificateVerification;
import com.college.certsystem.repository.CertificateVerificationRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Optional;

@Service
public class VerificationService {

    private final CertificateVerificationRepository verificationRepository;

    public VerificationService(CertificateVerificationRepository verificationRepository) {
        this.verificationRepository = verificationRepository;
    }

    @Transactional
    public Dtos.VerificationResponse verify(String certificateNumber) {
        if (certificateNumber == null || certificateNumber.trim().isEmpty()) {
            return invalid("Please provide a valid certificate number.");
        }
        String normalized = certificateNumber.trim().toUpperCase();
        Optional<CertificateVerification> opt = verificationRepository.findByCertificateNumberIgnoreCase(normalized);
        if (opt.isEmpty()) {
            return invalid("No issued certificate matches this certificate number.");
        }

        CertificateVerification v = opt.get();
        v.setVerificationCount(v.getVerificationCount() + 1);
        v.setLastVerifiedAt(Instant.now());
        verificationRepository.save(v);

        String statusLabel = v.getStatus() == CertificateStatus.REVOKED ? "REVOKED" : "VALID";
        String message = v.getStatus() == CertificateStatus.REVOKED
                ? "This certificate has been officially revoked by the college administration."
                : "This certificate is authentic and officially issued by the institution.";

        // Strict privacy filtering: never expose email, phone, passwords, comments, chat, or tokens.
        return new Dtos.VerificationResponse(
                statusLabel,
                v.getCertificateNumber(),
                v.getStudentName(),
                v.getRegistrationNumber(),
                v.getCourse(),
                v.getDepartment(),
                v.getCertificateTypeName(),
                v.getCollegeName(),
                v.getIssueDate(),
                v.getRevokedAt(),
                v.getFirstSignatoryName(),
                v.getFirstSignatoryDesignation(),
                v.getSecondSignatoryName(),
                v.getSecondSignatoryDesignation(),
                message
        );
    }

    private Dtos.VerificationResponse invalid(String message) {
        return new Dtos.VerificationResponse(
                "INVALID CERTIFICATE", null, null, null, null, null,
                null, null, null, null, null, null, null, null, message
        );
    }
}

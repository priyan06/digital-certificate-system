package com.college.certsystem.repository;

import com.college.certsystem.entity.CertificateVerification;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface CertificateVerificationRepository extends JpaRepository<CertificateVerification, Long> {
    Optional<CertificateVerification> findByCertificateNumberIgnoreCase(String certificateNumber);
    Optional<CertificateVerification> findByIssuedCertificateId(Long issuedCertificateId);
}

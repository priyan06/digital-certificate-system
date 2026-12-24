package com.college.certsystem.repository;

import com.college.certsystem.entity.CertificateSignature;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface CertificateSignatureRepository extends JpaRepository<CertificateSignature, Long> {
    List<CertificateSignature> findByRequestIdOrderBySignatoryOrderAsc(Long requestId);
    Optional<CertificateSignature> findByRequestIdAndSignatoryOrder(Long requestId, Integer signatoryOrder);
    boolean existsBySignatoryId(Long signatoryId);
    long countByRequestId(Long requestId);
}

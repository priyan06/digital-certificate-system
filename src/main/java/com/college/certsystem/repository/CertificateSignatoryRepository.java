package com.college.certsystem.repository;

import com.college.certsystem.entity.CertificateSignatory;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface CertificateSignatoryRepository extends JpaRepository<CertificateSignatory, Long> {
    List<CertificateSignatory> findByRequestIdOrderBySignatoryOrderAsc(Long requestId);
    Optional<CertificateSignatory> findByRequestIdAndSignatoryOrder(Long requestId, Integer signatoryOrder);
}

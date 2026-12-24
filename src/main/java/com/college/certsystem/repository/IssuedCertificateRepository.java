package com.college.certsystem.repository;

import com.college.certsystem.entity.CertificateStatus;
import com.college.certsystem.entity.IssuedCertificate;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface IssuedCertificateRepository extends JpaRepository<IssuedCertificate, Long> {
    Optional<IssuedCertificate> findByCertificateNumberIgnoreCase(String certificateNumber);
    Optional<IssuedCertificate> findByRequestId(Long requestId);
    List<IssuedCertificate> findByStudentIdOrderByIssuedAtDesc(Long studentId);
    List<IssuedCertificate> findAllByOrderByIssuedAtDesc();
    boolean existsByCertificateNumber(String certificateNumber);
    long countByStatus(CertificateStatus status);
    long countByStudentIdAndStatus(Long studentId, CertificateStatus status);
}

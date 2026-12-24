package com.college.certsystem.repository;

import com.college.certsystem.entity.CertificateRequestField;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface CertificateRequestFieldRepository extends JpaRepository<CertificateRequestField, Long> {
    List<CertificateRequestField> findByRequestIdOrderByIdAsc(Long requestId);
    void deleteByRequestId(Long requestId);
}

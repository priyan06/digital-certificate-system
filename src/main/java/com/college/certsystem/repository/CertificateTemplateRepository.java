package com.college.certsystem.repository;

import com.college.certsystem.entity.CertificateTemplate;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface CertificateTemplateRepository extends JpaRepository<CertificateTemplate, Long> {
    Optional<CertificateTemplate> findByCertificateTypeId(Long certificateTypeId);
    Optional<CertificateTemplate> findByTemplateCode(String templateCode);
    List<CertificateTemplate> findAllByOrderByCertificateTypeDisplayOrderAsc();
}

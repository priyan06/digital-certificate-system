package com.college.certsystem.repository;

import com.college.certsystem.entity.CertificateType;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface CertificateTypeRepository extends JpaRepository<CertificateType, Long> {
    List<CertificateType> findByActiveTrueOrderByDisplayOrderAsc();
    Optional<CertificateType> findByCode(String code);
}

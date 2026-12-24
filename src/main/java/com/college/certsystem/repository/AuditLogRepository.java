package com.college.certsystem.repository;

import com.college.certsystem.entity.AuditLog;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AuditLogRepository extends JpaRepository<AuditLog, Long> {
    List<AuditLog> findByRequestNumberOrderByCreatedAtDesc(String requestNumber);
    Page<AuditLog> findAllByOrderByCreatedAtDesc(Pageable pageable);
}

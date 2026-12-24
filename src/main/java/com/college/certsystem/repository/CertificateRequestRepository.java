package com.college.certsystem.repository;

import com.college.certsystem.entity.CertificateRequest;
import com.college.certsystem.entity.RequestStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface CertificateRequestRepository extends JpaRepository<CertificateRequest, Long> {

    Optional<CertificateRequest> findByIdAndDeletedFalse(Long id);
    Optional<CertificateRequest> findByRequestNumberAndDeletedFalse(String requestNumber);
    boolean existsByRequestNumber(String requestNumber);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT r FROM CertificateRequest r WHERE r.id = :id AND r.deleted = false")
    Optional<CertificateRequest> findByIdForUpdate(@Param("id") Long id);

    List<CertificateRequest> findTop10ByDeletedFalseOrderByCreatedAtDesc();
    List<CertificateRequest> findByStudentIdAndDeletedFalseOrderByCreatedAtDesc(Long studentId);
    List<CertificateRequest> findTop5ByStudentIdAndDeletedFalseOrderByCreatedAtDesc(Long studentId);

    long countByDeletedFalse();
    long countByStatusAndDeletedFalse(RequestStatus status);
    long countByStatusInAndDeletedFalse(Collection<RequestStatus> statuses);
    long countByStudentIdAndDeletedFalse(Long studentId);
    long countByStudentIdAndStatusAndDeletedFalse(Long studentId, RequestStatus status);
    long countByStudentIdAndStatusInAndDeletedFalse(Long studentId, Collection<RequestStatus> statuses);

    @Query("""
        SELECT r FROM CertificateRequest r
        WHERE r.deleted = false
          AND (:status IS NULL OR r.status = :status)
          AND (:certificateTypeId IS NULL OR r.certificateType.id = :certificateTypeId)
          AND (:studentId IS NULL OR r.student.id = :studentId)
          AND (:fromDate IS NULL OR r.createdAt >= :fromDate)
          AND (:toDate IS NULL OR r.createdAt <= :toDate)
          AND (:search IS NULL OR :search = ''
               OR LOWER(r.requestNumber) LIKE LOWER(CONCAT('%', :search, '%'))
               OR LOWER(r.student.fullName) LIKE LOWER(CONCAT('%', :search, '%'))
               OR LOWER(r.student.registrationNumber) LIKE LOWER(CONCAT('%', :search, '%'))
               OR LOWER(r.certificateType.name) LIKE LOWER(CONCAT('%', :search, '%')))
    """)
    Page<CertificateRequest> searchRequests(
            @Param("search") String search,
            @Param("status") RequestStatus status,
            @Param("certificateTypeId") Long certificateTypeId,
            @Param("studentId") Long studentId,
            @Param("fromDate") Instant fromDate,
            @Param("toDate") Instant toDate,
            Pageable pageable);

    @Query("SELECT r.status, COUNT(r) FROM CertificateRequest r WHERE r.deleted = false GROUP BY r.status")
    List<Object[]> countGroupedByStatus();

    @Query("SELECT r.certificateType.name, COUNT(r) FROM CertificateRequest r WHERE r.deleted = false GROUP BY r.certificateType.name ORDER BY COUNT(r) DESC")
    List<Object[]> countGroupedByCertificateType();

    @Query("SELECT r.createdAt, r.issuedAt FROM CertificateRequest r WHERE r.deleted = false AND r.status = 'ISSUED' AND r.issuedAt IS NOT NULL")
    List<Object[]> findIssuedTimestamps();

    @Query("SELECT r.createdAt FROM CertificateRequest r WHERE r.deleted = false AND r.createdAt >= :since")
    List<Instant> findRequestDatesSince(@Param("since") Instant since);
}

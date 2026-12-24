package com.college.certsystem.service;

import com.college.certsystem.config.AppProperties;
import com.college.certsystem.dto.Dtos;
import com.college.certsystem.entity.CertificateStatus;
import com.college.certsystem.entity.RequestStatus;
import com.college.certsystem.repository.CertificateRequestRepository;
import com.college.certsystem.repository.IssuedCertificateRepository;
import com.college.certsystem.repository.StudentRepository;
import org.springframework.stereotype.Service;

import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;

@Service
public class AdminDashboardService {

    private static final List<RequestStatus> REJECTED_STATUSES = List.of(
            RequestStatus.REJECTED_BY_FIRST_SIGNATORY,
            RequestStatus.REJECTED_BY_SECOND_SIGNATORY,
            RequestStatus.REJECTED_BY_ADMIN
    );

    private final StudentRepository studentRepository;
    private final CertificateRequestRepository requestRepository;
    private final IssuedCertificateRepository issuedRepository;
    private final CertificateRequestService requestService;
    private final AppProperties appProperties;

    public AdminDashboardService(StudentRepository studentRepository,
                                 CertificateRequestRepository requestRepository,
                                 IssuedCertificateRepository issuedRepository,
                                 CertificateRequestService requestService,
                                 AppProperties appProperties) {
        this.studentRepository = studentRepository;
        this.requestRepository = requestRepository;
        this.issuedRepository = issuedRepository;
        this.requestService = requestService;
        this.appProperties = appProperties;
    }

    public Dtos.AdminDashboardDto getAdminDashboard() {
        long totalStudents = studentRepository.countByDeletedFalse();
        long totalRequests = requestRepository.countByDeletedFalse();
        long pending = requestRepository.countByStatusAndDeletedFalse(RequestStatus.SUBMITTED);
        long underReview = requestRepository.countByStatusAndDeletedFalse(RequestStatus.UNDER_REVIEW);
        long awaitFirst = requestRepository.countByStatusAndDeletedFalse(RequestStatus.AWAITING_FIRST_SIGNATURE);
        long awaitSecond = requestRepository.countByStatusAndDeletedFalse(RequestStatus.AWAITING_SECOND_SIGNATURE);
        long awaitIssuance = requestRepository.countByStatusAndDeletedFalse(RequestStatus.AWAITING_FINAL_ISSUANCE);
        long rejected = requestRepository.countByStatusInAndDeletedFalse(REJECTED_STATUSES);
        long issued = issuedRepository.countByStatus(CertificateStatus.ISSUED);
        long approved = awaitIssuance + issued;

        // Average processing time (days & hours) only for issued certificates
        List<Object[]> timestamps = requestRepository.findIssuedTimestamps();
        long avgDays = 0;
        long avgHours = 0;
        if (!timestamps.isEmpty()) {
            long totalHours = 0;
            for (Object[] row : timestamps) {
                Instant created = (Instant) row[0];
                Instant done = (Instant) row[1];
                totalHours += Math.max(0, Duration.between(created, done).toHours());
            }
            long avgTotalHours = totalHours / timestamps.size();
            avgDays = avgTotalHours / 24;
            avgHours = avgTotalHours % 24;
        }
        String avgFormatted = avgDays + "d " + avgHours + "h";

        // Monthly requests for last 6 months
        ZoneId zone = ZoneId.of(appProperties.getTimezone());
        YearMonth currentYm = YearMonth.now(zone);
        Map<YearMonth, Long> monthlyMap = new LinkedHashMap<>();
        for (int i = 5; i >= 0; i--) {
            monthlyMap.put(currentYm.minusMonths(i), 0L);
        }
        Instant sixMonthsAgo = currentYm.minusMonths(5).atDay(1).atStartOfDay(zone).toInstant();
        for (Instant created : requestRepository.findRequestDatesSince(sixMonthsAgo)) {
            YearMonth ym = YearMonth.from(created.atZone(zone));
            if (monthlyMap.containsKey(ym)) {
                monthlyMap.put(ym, monthlyMap.get(ym) + 1);
            }
        }
        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("MMM yyyy");
        List<Dtos.MonthlyStat> monthlyStats = monthlyMap.entrySet().stream()
                .map(e -> new Dtos.MonthlyStat(e.getKey().format(fmt), e.getValue()))
                .toList();

        // Status distribution
        List<Dtos.LabelCount> statusDist = requestRepository.countGroupedByStatus().stream()
                .map(row -> new Dtos.LabelCount(String.valueOf(row[0]), ((Number) row[1]).longValue()))
                .toList();

        // Certificate types requested
        List<Dtos.LabelCount> typeCounts = requestRepository.countGroupedByCertificateType().stream()
                .map(row -> new Dtos.LabelCount(String.valueOf(row[0]), ((Number) row[1]).longValue()))
                .toList();

        List<Dtos.CertificateRequestSummaryDto> recent = requestRepository
                .findTop10ByDeletedFalseOrderByCreatedAtDesc().stream()
                .map(requestService::toSummary)
                .toList();

        return new Dtos.AdminDashboardDto(
                totalStudents, totalRequests, pending, underReview,
                awaitFirst, awaitSecond, awaitIssuance, approved,
                rejected, issued, avgDays, avgHours, avgFormatted,
                monthlyStats, approved, rejected, statusDist, typeCounts, recent
        );
    }

    public Dtos.StudentDashboardDto getStudentDashboard(Long studentId) {
        long total = requestRepository.countByStudentIdAndDeletedFalse(studentId);
        long pending = requestRepository.countByStudentIdAndStatusAndDeletedFalse(studentId, RequestStatus.SUBMITTED);
        long underReview = requestRepository.countByStudentIdAndStatusAndDeletedFalse(studentId, RequestStatus.UNDER_REVIEW);
        long awaitFirst = requestRepository.countByStudentIdAndStatusAndDeletedFalse(studentId, RequestStatus.AWAITING_FIRST_SIGNATURE);
        long awaitSecond = requestRepository.countByStudentIdAndStatusAndDeletedFalse(studentId, RequestStatus.AWAITING_SECOND_SIGNATURE);
        long awaitIssuance = requestRepository.countByStudentIdAndStatusAndDeletedFalse(studentId, RequestStatus.AWAITING_FINAL_ISSUANCE);
        long rejected = requestRepository.countByStudentIdAndStatusInAndDeletedFalse(studentId, REJECTED_STATUSES);
        long issued = issuedRepository.countByStudentIdAndStatus(studentId, CertificateStatus.ISSUED);

        List<Dtos.CertificateRequestSummaryDto> recent = requestRepository
                .findTop5ByStudentIdAndDeletedFalseOrderByCreatedAtDesc(studentId).stream()
                .map(requestService::toSummary)
                .toList();

        return new Dtos.StudentDashboardDto(
                total, pending, underReview, awaitFirst, awaitSecond,
                awaitIssuance + issued, rejected, issued, recent
        );
    }
}

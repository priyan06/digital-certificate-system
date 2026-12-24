package com.college.certsystem.controller;

import com.college.certsystem.dto.Dtos;
import com.college.certsystem.repository.AuditLogRepository;
import com.college.certsystem.service.AdminDashboardService;
import org.springframework.data.domain.PageRequest;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/admin/dashboard")
public class AdminDashboardController {

    private final AdminDashboardService dashboardService;
    private final AuditLogRepository auditLogRepository;

    public AdminDashboardController(AdminDashboardService dashboardService,
                                    AuditLogRepository auditLogRepository) {
        this.dashboardService = dashboardService;
        this.auditLogRepository = auditLogRepository;
    }

    @GetMapping
    public Dtos.AdminDashboardDto getDashboard() {
        return dashboardService.getAdminDashboard();
    }

    @GetMapping("/audit-logs")
    public Object getAuditLogs(@RequestParam(defaultValue = "0") int page,
                               @RequestParam(defaultValue = "25") int size) {
        return auditLogRepository.findAllByOrderByCreatedAtDesc(PageRequest.of(page, Math.min(size, 100)));
    }
}

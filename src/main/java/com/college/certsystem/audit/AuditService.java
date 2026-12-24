package com.college.certsystem.audit;

import com.college.certsystem.entity.AuditLog;
import com.college.certsystem.entity.CertificateRequest;
import com.college.certsystem.entity.RequestStatus;
import com.college.certsystem.entity.RequestStatusHistory;
import com.college.certsystem.repository.AuditLogRepository;
import com.college.certsystem.repository.RequestStatusHistoryRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuditService {

    private final AuditLogRepository auditLogRepository;
    private final RequestStatusHistoryRepository historyRepository;

    public AuditService(AuditLogRepository auditLogRepository,
                        RequestStatusHistoryRepository historyRepository) {
        this.auditLogRepository = auditLogRepository;
        this.historyRepository = historyRepository;
    }

    @Transactional
    public void recordRequestTransition(CertificateRequest request,
                                        String actionName,
                                        RequestStatus previousStatus,
                                        RequestStatus newStatus,
                                        String performedBy,
                                        String performedRole,
                                        String comments,
                                        String rejectionReason,
                                        String ipAddress) {
        RequestStatusHistory h = new RequestStatusHistory();
        h.setRequest(request);
        h.setActionName(actionName);
        h.setPreviousStatus(previousStatus == null ? null : previousStatus.name());
        h.setNewStatus(newStatus.name());
        h.setPerformedBy(performedBy);
        h.setPerformedRole(performedRole);
        h.setComments(comments);
        h.setRejectionReason(rejectionReason);
        historyRepository.save(h);

        logAction(request.getRequestNumber(), actionName, "CERTIFICATE_REQUEST",
                String.valueOf(request.getId()),
                previousStatus == null ? null : previousStatus.name(),
                newStatus.name(), performedBy, performedRole, ipAddress, comments, rejectionReason);
    }

    @Transactional
    public void logAction(String requestNumber,
                          String actionName,
                          String entityType,
                          String entityId,
                          String previousStatus,
                          String newStatus,
                          String performedBy,
                          String userRole,
                          String ipAddress,
                          String comments,
                          String rejectionReason) {
        AuditLog log = new AuditLog();
        log.setRequestNumber(requestNumber);
        log.setActionName(actionName);
        log.setEntityType(entityType);
        log.setEntityId(entityId);
        log.setPreviousStatus(previousStatus);
        log.setNewStatus(newStatus);
        log.setPerformedBy(performedBy);
        log.setUserRole(userRole);
        log.setIpAddress(ipAddress);
        log.setComments(comments);
        log.setRejectionReason(rejectionReason);
        auditLogRepository.save(log);
    }
}

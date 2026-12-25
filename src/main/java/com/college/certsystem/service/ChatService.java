package com.college.certsystem.service;

import com.college.certsystem.dto.Dtos;
import com.college.certsystem.email.NotificationCoordinator;
import com.college.certsystem.entity.CertificateRequest;
import com.college.certsystem.entity.RequestMessage;
import com.college.certsystem.entity.RequestStatus;
import com.college.certsystem.entity.UserRole;
import com.college.certsystem.exception.ForbiddenActionException;
import com.college.certsystem.exception.ResourceNotFoundException;
import com.college.certsystem.exception.WorkflowException;
import com.college.certsystem.repository.CertificateRequestRepository;
import com.college.certsystem.repository.RequestMessageRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class ChatService {

    private final CertificateRequestRepository requestRepository;
    private final RequestMessageRepository messageRepository;
    private final NotificationCoordinator notifications;

    public ChatService(CertificateRequestRepository requestRepository,
                       RequestMessageRepository messageRepository,
                       NotificationCoordinator notifications) {
        this.requestRepository = requestRepository;
        this.messageRepository = messageRepository;
        this.notifications = notifications;
    }

    @Transactional
    public Dtos.ChatMessageDto postAdminMessage(Long requestId, String adminName, String adminEmail, String body) {
        CertificateRequest req = requestRepository.findByIdAndDeletedFalse(requestId)
                .orElseThrow(() -> new ResourceNotFoundException("Certificate request not found"));
        ensureChatOpen(req);

        RequestMessage msg = saveMessage(req, adminName, adminEmail, UserRole.ADMIN, body.trim(), false);
        notifications.notifyChatMessage(req, adminName, true, msg.getMessageBody());
        return toDto(msg);
    }

    @Transactional
    public Dtos.ChatMessageDto postStudentMessage(Long requestId, Long studentId, String body) {
        CertificateRequest req = requestRepository.findByIdAndDeletedFalse(requestId)
                .orElseThrow(() -> new ResourceNotFoundException("Certificate request not found"));
        if (!req.getStudent().getId().equals(studentId)) {
            throw new ForbiddenActionException("You can only message on your own requests.");
        }
        ensureChatOpen(req);

        RequestMessage msg = saveMessage(req, req.getStudent().getFullName(), req.getStudent().getEmail(),
                UserRole.STUDENT, body.trim(), false);
        notifications.notifyChatMessage(req, req.getStudent().getFullName(), false, msg.getMessageBody());
        return toDto(msg);
    }

    @Transactional
    public void addSystemMessage(CertificateRequest req, String senderName, String senderEmail, UserRole role, String body) {
        saveMessage(req, senderName, senderEmail, role, body, true);
    }

    public List<Dtos.ChatMessageDto> getMessages(Long requestId) {
        return messageRepository.findByRequestIdOrderByCreatedAtAsc(requestId).stream()
                .map(this::toDto)
                .toList();
    }

    private void ensureChatOpen(CertificateRequest req) {
        RequestStatus st = req.getStatus();
        if (st.isTerminal()) {
            if (st == RequestStatus.ISSUED) {
                throw new WorkflowException("This certificate request has been completed. Communication is now closed.");
            }
            if (st == RequestStatus.CANCELLED) {
                throw new WorkflowException("This certificate request has been cancelled. Communication is now closed.");
            }
            throw new WorkflowException("This certificate request has been rejected. Communication is now closed.");
        }
    }

    private RequestMessage saveMessage(CertificateRequest req, String senderName, String senderEmail,
                                       UserRole role, String body, boolean system) {
        RequestMessage m = new RequestMessage();
        m.setRequest(req);
        m.setSenderName(senderName);
        m.setSenderEmail(senderEmail);
        m.setSenderRole(role);
        m.setMessageBody(body);
        m.setSystemMessage(system);
        return messageRepository.save(m);
    }

    private Dtos.ChatMessageDto toDto(RequestMessage m) {
        return new Dtos.ChatMessageDto(
                m.getId(), m.getSenderName(), m.getSenderRole().name(),
                m.getMessageBody(), m.isSystemMessage(), m.getCreatedAt()
        );
    }
}

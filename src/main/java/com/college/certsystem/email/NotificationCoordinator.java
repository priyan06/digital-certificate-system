package com.college.certsystem.email;

import com.college.certsystem.config.AppProperties;
import com.college.certsystem.entity.CertificateRequest;
import com.college.certsystem.entity.CertificateSignatory;
import com.college.certsystem.entity.IssuedCertificate;
import com.college.certsystem.entity.Student;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.Map;

@Service
public class NotificationCoordinator {

    private static final Logger log = LoggerFactory.getLogger(NotificationCoordinator.class);

    private final ResendEmailService emailService;
    private final AppProperties appProperties;

    public NotificationCoordinator(ResendEmailService emailService, AppProperties appProperties) {
        this.emailService = emailService;
        this.appProperties = appProperties;
    }

    public void notifyStudentCreated(Student student, String tempPassword) {
        Map<String, Object> vars = new HashMap<>();
        vars.put("title", "Welcome to the Digital Certificate Portal");
        vars.put("message", "Your student account has been created by the college administrator. Please log in using the credentials below and change your temporary password immediately upon first login.");
        vars.put("highlightLabel", "Temporary Login Credentials");
        vars.put("highlightValue", "Email: " + student.getEmail() + " | Registration No: " + student.getRegistrationNumber() + " | Temporary Password: " + tempPassword);
        vars.put("ctaUrl", appProperties.getBaseUrl() + "/login");
        vars.put("ctaLabel", "Log In to Student Portal");
        safeSend("STUDENT_WELCOME:" + student.getId(), null, student.getEmail(), student.getFullName(),
                "Welcome! Your College Certificate Portal Account", "STUDENT_WELCOME", "notification", vars);

        // Notify admin as well
        Map<String, Object> adminVars = new HashMap<>();
        adminVars.put("title", "New Student Account Created");
        adminVars.put("message", "A new student account has been created: " + student.getFullName() + " (" + student.getRegistrationNumber() + ", " + student.getDepartment() + ").");
        adminVars.put("ctaUrl", appProperties.getBaseUrl() + "/admin");
        adminVars.put("ctaLabel", "Open Admin Dashboard");
        safeSend("ADMIN_STUDENT_CREATED:" + student.getId(), null, appProperties.getAdmin().getEmail(),
                appProperties.getAdmin().getName(), "Student Account Created: " + student.getRegistrationNumber(),
                "ADMIN_STUDENT_CREATED", "notification", adminVars);
    }

    public void notifyPasswordChanged(Student student) {
        Map<String, Object> vars = new HashMap<>();
        vars.put("title", "Password Changed Successfully");
        vars.put("message", "Your password for the Digital Certificate Portal was changed. If you did not make this change, contact the administrator immediately.");
        vars.put("ctaUrl", appProperties.getBaseUrl() + "/login");
        vars.put("ctaLabel", "Open Portal");
        safeSend("PWD_CHANGED:" + student.getId() + ":" + System.currentTimeMillis(), null,
                student.getEmail(), student.getFullName(), "Security Notice: Password Changed",
                "PASSWORD_CHANGED", "notification", vars);
    }

    public void notifyRequestSubmitted(CertificateRequest req) {
        String keyBase = req.getRequestNumber() + ":SUBMITTED:";
        Map<String, Object> sVars = baseRequestVars(req, "Certificate Request Submitted",
                "Your request for " + req.getCertificateType().getName() + " has been submitted successfully and is awaiting administrator review.");
        sVars.put("ctaUrl", appProperties.getBaseUrl() + "/student");
        sVars.put("ctaLabel", "Track Request");
        safeSend(keyBase + "STUDENT", req, req.getStudent().getEmail(), req.getStudent().getFullName(),
                "Request Submitted: " + req.getRequestNumber(), "REQUEST_SUBMITTED_STUDENT", "notification", sVars);

        Map<String, Object> aVars = baseRequestVars(req, "New Certificate Request Received",
                req.getStudent().getFullName() + " (" + req.getStudent().getRegistrationNumber() + ") has submitted a request for " + req.getCertificateType().getName() + ".");
        aVars.put("ctaUrl", appProperties.getBaseUrl() + "/admin");
        aVars.put("ctaLabel", "Review Request");
        safeSend(keyBase + "ADMIN", req, appProperties.getAdmin().getEmail(), appProperties.getAdmin().getName(),
                "New Request: " + req.getRequestNumber() + " - " + req.getCertificateType().getName(),
                "REQUEST_SUBMITTED_ADMIN", "notification", aVars);
    }

    public void notifyRequestReviewed(CertificateRequest req) {
        Map<String, Object> vars = baseRequestVars(req, "Request Under Review",
                "Your certificate request for " + req.getCertificateType().getName() + " is now under review by the administrator.");
        vars.put("ctaUrl", appProperties.getBaseUrl() + "/student");
        vars.put("ctaLabel", "View Status");
        safeSend(req.getRequestNumber() + ":REVIEWED:STUDENT", req, req.getStudent().getEmail(), req.getStudent().getFullName(),
                "Request Under Review: " + req.getRequestNumber(), "REQUEST_REVIEWED", "notification", vars);
    }

    public void notifySigningRequest(CertificateRequest req, CertificateSignatory signatory, String rawToken) {
        String signingUrl = appProperties.getBaseUrl() + "/sign?token=" + rawToken;
        Map<String, Object> vars = baseRequestVars(req, "Signature Required: " + req.getCertificateType().getName(),
                "You have been assigned as Signatory " + signatory.getSignatoryOrder() + " (" + signatory.getDesignation() + ") to review and electronically sign the certificate below.");
        vars.put("signatoryName", signatory.getSignatoryName());
        vars.put("signatoryDesignation", signatory.getDesignation());
        vars.put("signatoryOrder", signatory.getSignatoryOrder());
        vars.put("signingUrl", signingUrl);
        vars.put("expiryHours", appProperties.getSigning().getTokenExpiryHours());
        safeSend(req.getRequestNumber() + ":SIGN_REQ:" + signatory.getSignatoryOrder() + ":" + System.currentTimeMillis(),
                req, signatory.getEmail(), signatory.getSignatoryName(),
                "Action Required: Sign Certificate Request " + req.getRequestNumber(),
                "SIGNING_REQUEST_" + signatory.getSignatoryOrder(), "signing-request", vars);
    }

    public void notifySignatureApproved(CertificateRequest req, CertificateSignatory signatory) {
        String step = signatory.getSignatoryOrder() == 1 ? "FIRST" : "SECOND";
        String nextText = signatory.getSignatoryOrder() == 1
                ? "The request has now been routed to the second authorized signatory."
                : "Both signatures are complete! The certificate is ready for final issuance by the administrator.";

        Map<String, Object> sVars = baseRequestVars(req, step + " Signature Approved",
                signatory.getSignatoryName() + " (" + signatory.getDesignation() + ") has approved and signed your request. " + nextText);
        sVars.put("ctaUrl", appProperties.getBaseUrl() + "/student");
        sVars.put("ctaLabel", "Track Progress");
        safeSend(req.getRequestNumber() + ":SIG" + signatory.getSignatoryOrder() + "_OK:STUDENT",
                req, req.getStudent().getEmail(), req.getStudent().getFullName(),
                "Signature " + signatory.getSignatoryOrder() + " Approved: " + req.getRequestNumber(),
                "SIGNATURE_" + signatory.getSignatoryOrder() + "_APPROVED_STUDENT", "notification", sVars);

        Map<String, Object> aVars = baseRequestVars(req, step + " Signature Completed",
                signatory.getSignatoryName() + " (" + signatory.getDesignation() + ") approved request " + req.getRequestNumber() + ". " + nextText);
        aVars.put("ctaUrl", appProperties.getBaseUrl() + "/admin");
        aVars.put("ctaLabel", signatory.getSignatoryOrder() == 2 ? "Issue Certificate" : "View Request");
        safeSend(req.getRequestNumber() + ":SIG" + signatory.getSignatoryOrder() + "_OK:ADMIN",
                req, appProperties.getAdmin().getEmail(), appProperties.getAdmin().getName(),
                signatory.getSignatoryOrder() == 2
                        ? "Ready for Issuance: " + req.getRequestNumber()
                        : "First Signature Approved: " + req.getRequestNumber(),
                "SIGNATURE_" + signatory.getSignatoryOrder() + "_APPROVED_ADMIN", "notification", aVars);
    }

    public void notifyRequestRejected(CertificateRequest req, String rejectedByLabel, String reason) {
        Map<String, Object> sVars = baseRequestVars(req, "Certificate Request Rejected",
                "Your request " + req.getRequestNumber() + " was rejected by " + rejectedByLabel + ". This request is now closed and read-only. You may submit a new request if needed.");
        sVars.put("highlightLabel", "Rejection Reason");
        sVars.put("highlightValue", reason);
        sVars.put("ctaUrl", appProperties.getBaseUrl() + "/student");
        sVars.put("ctaLabel", "View Details");
        safeSend(req.getRequestNumber() + ":REJECTED:STUDENT", req, req.getStudent().getEmail(), req.getStudent().getFullName(),
                "Request Rejected: " + req.getRequestNumber(), "REQUEST_REJECTED_STUDENT", "notification", sVars);

        Map<String, Object> aVars = baseRequestVars(req, "Certificate Request Rejected",
                "Request " + req.getRequestNumber() + " was rejected by " + rejectedByLabel + ". All remaining signing links have been invalidated.");
        aVars.put("highlightLabel", "Rejection Reason");
        aVars.put("highlightValue", reason);
        aVars.put("ctaUrl", appProperties.getBaseUrl() + "/admin");
        aVars.put("ctaLabel", "Open Request");
        safeSend(req.getRequestNumber() + ":REJECTED:ADMIN", req, appProperties.getAdmin().getEmail(), appProperties.getAdmin().getName(),
                "Request Rejected: " + req.getRequestNumber(), "REQUEST_REJECTED_ADMIN", "notification", aVars);
    }

    public void notifyCertificateIssued(CertificateRequest req, IssuedCertificate cert) {
        Map<String, Object> vars = baseRequestVars(req, "Your Certificate Has Been Issued!",
                "Congratulations! Your " + req.getCertificateType().getName() + " has been officially signed and issued. You can download the PDF and verify it publicly using the certificate number below.");
        vars.put("highlightLabel", "Certificate Number");
        vars.put("highlightValue", cert.getCertificateNumber());
        vars.put("ctaUrl", cert.getVerificationUrl());
        vars.put("ctaLabel", "Verify Certificate");
        safeSend(req.getRequestNumber() + ":ISSUED:STUDENT", req, req.getStudent().getEmail(), req.getStudent().getFullName(),
                "Certificate Issued: " + cert.getCertificateNumber(), "CERTIFICATE_ISSUED", "notification", vars);
    }

    public void notifyCertificateRevoked(IssuedCertificate cert, String reason) {
        CertificateRequest req = cert.getRequest();
        Map<String, Object> vars = baseRequestVars(req, "Certificate Revoked",
                "Your issued certificate (" + cert.getCertificateNumber() + ") has been revoked by the college administrator. Public verification now displays REVOKED.");
        vars.put("highlightLabel", "Revocation Reason");
        vars.put("highlightValue", reason);
        vars.put("ctaUrl", cert.getVerificationUrl());
        vars.put("ctaLabel", "Check Verification Status");
        safeSend(cert.getCertificateNumber() + ":REVOKED:STUDENT", req, cert.getStudent().getEmail(), cert.getStudent().getFullName(),
                "Important: Certificate Revoked - " + cert.getCertificateNumber(), "CERTIFICATE_REVOKED", "notification", vars);
    }

    public void notifyChatMessage(CertificateRequest req, String senderName, boolean fromAdmin, String messageBody) {
        String recipientEmail = fromAdmin ? req.getStudent().getEmail() : appProperties.getAdmin().getEmail();
        String recipientName = fromAdmin ? req.getStudent().getFullName() : appProperties.getAdmin().getName();
        Map<String, Object> vars = baseRequestVars(req, fromAdmin ? "New Message from Administrator" : "New Reply from Student",
                senderName + " sent a message regarding request " + req.getRequestNumber() + ":");
        vars.put("highlightLabel", "Message");
        vars.put("highlightValue", messageBody);
        vars.put("ctaUrl", appProperties.getBaseUrl() + (fromAdmin ? "/student" : "/admin"));
        vars.put("ctaLabel", "Open Conversation");
        safeSend(req.getRequestNumber() + ":MSG:" + System.currentTimeMillis(), req, recipientEmail, recipientName,
                "New Message on Request " + req.getRequestNumber(),
                fromAdmin ? "CHAT_ADMIN_TO_STUDENT" : "CHAT_STUDENT_TO_ADMIN", "notification", vars);
    }

    private Map<String, Object> baseRequestVars(CertificateRequest req, String title, String message) {
        Map<String, Object> vars = new HashMap<>();
        vars.put("title", title);
        vars.put("message", message);
        vars.put("requestNumber", req.getRequestNumber());
        vars.put("studentName", req.getStudent().getFullName());
        vars.put("registrationNumber", req.getStudent().getRegistrationNumber());
        vars.put("certificateType", req.getCertificateType().getName());
        return vars;
    }

    private void safeSend(String idempotencyKey, CertificateRequest req, String toEmail, String toName,
                          String subject, String eventType, String template, Map<String, Object> vars) {
        try {
            emailService.sendTemplatedEmail(idempotencyKey, req, toEmail, toName, subject, eventType, template, vars);
        } catch (Exception ex) {
            log.error("Failed to queue/send email event={} to={}: {}", eventType, toEmail, ex.getMessage());
        }
    }
}

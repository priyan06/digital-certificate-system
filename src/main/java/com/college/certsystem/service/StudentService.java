package com.college.certsystem.service;

import com.college.certsystem.audit.AuditService;
import com.college.certsystem.dto.Dtos;
import com.college.certsystem.email.NotificationCoordinator;
import com.college.certsystem.entity.Student;
import com.college.certsystem.entity.UserRole;
import com.college.certsystem.exception.ApiException;
import com.college.certsystem.exception.ResourceNotFoundException;
import com.college.certsystem.repository.CertificateRequestRepository;
import com.college.certsystem.repository.StudentRepository;
import com.college.certsystem.validation.PasswordValidator;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.security.SecureRandom;

@Service
public class StudentService {

    private static final String TEMP_CHARS = "ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnopqrstuvwxyz23456789@#$!";
    private static final SecureRandom RANDOM = new SecureRandom();

    private final StudentRepository studentRepository;
    private final CertificateRequestRepository requestRepository;
    private final PasswordEncoder passwordEncoder;
    private final PasswordValidator passwordValidator;
    private final NotificationCoordinator notifications;
    private final AuditService auditService;

    public StudentService(StudentRepository studentRepository,
                          CertificateRequestRepository requestRepository,
                          PasswordEncoder passwordEncoder,
                          PasswordValidator passwordValidator,
                          NotificationCoordinator notifications,
                          AuditService auditService) {
        this.studentRepository = studentRepository;
        this.requestRepository = requestRepository;
        this.passwordEncoder = passwordEncoder;
        this.passwordValidator = passwordValidator;
        this.notifications = notifications;
        this.auditService = auditService;
    }

    @Transactional
    public Dtos.StudentResponse createStudent(Dtos.CreateStudentRequest req, String adminEmail, String ip) {
        String email = req.email().trim().toLowerCase();
        String regNo = req.registrationNumber().trim().toUpperCase();

        if (studentRepository.existsByEmailIgnoreCase(email)) {
            throw new ApiException(HttpStatus.CONFLICT, "A student with this email already exists.");
        }
        if (studentRepository.existsByRegistrationNumberIgnoreCase(regNo)) {
            throw new ApiException(HttpStatus.CONFLICT, "A student with this registration number already exists.");
        }

        String tempPassword = StringUtils.hasText(req.temporaryPassword())
                ? req.temporaryPassword().trim()
                : generateTempPassword();

        if (!passwordValidator.isStrong(tempPassword)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, passwordValidator.policyMessage());
        }

        Student s = new Student();
        s.setRegistrationNumber(regNo);
        s.setFullName(req.fullName().trim());
        s.setEmail(email);
        s.setMobileNumber(req.mobileNumber() == null ? null : req.mobileNumber().trim());
        s.setDepartment(req.department().trim());
        s.setCourse(req.course().trim());
        s.setAcademicYear(req.academicYear().trim());
        s.setAdmissionYear(req.admissionYear());
        s.setPasswordHash(passwordEncoder.encode(tempPassword));
        s.setMustChangePassword(true);
        s.setActive(true);
        s.setDeleted(false);

        Student saved = studentRepository.save(s);
        auditService.logAction(null, "STUDENT_CREATED", "STUDENT", String.valueOf(saved.getId()),
                null, "ACTIVE", adminEmail, UserRole.ADMIN.name(), ip,
                "Created student " + saved.getRegistrationNumber(), null);

        notifications.notifyStudentCreated(saved, tempPassword);
        return toDto(saved);
    }

    public Page<Dtos.StudentResponse> searchStudents(String search, String department, Boolean active, Pageable pageable) {
        return studentRepository.searchStudents(search, department, active, pageable).map(this::toDto);
    }

    public Dtos.StudentResponse getStudent(Long id) {
        return toDto(getEntity(id));
    }

    public Student getEntity(Long id) {
        return studentRepository.findByIdAndDeletedFalse(id)
                .orElseThrow(() -> new ResourceNotFoundException("Student not found"));
    }

    @Transactional
    public Dtos.StudentResponse updateStudentByAdmin(Long id, Dtos.UpdateStudentRequest req, String adminEmail, String ip) {
        Student s = getEntity(id);
        s.setFullName(req.fullName().trim());
        s.setMobileNumber(req.mobileNumber() == null ? null : req.mobileNumber().trim());
        s.setDepartment(req.department().trim());
        s.setCourse(req.course().trim());
        s.setAcademicYear(req.academicYear().trim());
        s.setAdmissionYear(req.admissionYear());
        Student saved = studentRepository.save(s);

        auditService.logAction(null, "STUDENT_UPDATED", "STUDENT", String.valueOf(saved.getId()),
                null, saved.isActive() ? "ACTIVE" : "INACTIVE", adminEmail, UserRole.ADMIN.name(), ip,
                "Updated student profile " + saved.getRegistrationNumber(), null);
        return toDto(saved);
    }

    @Transactional
    public Dtos.StudentResponse setStudentActive(Long id, boolean active, String adminEmail, String ip) {
        Student s = getEntity(id);
        String prev = s.isActive() ? "ACTIVE" : "INACTIVE";
        s.setActive(active);
        Student saved = studentRepository.save(s);
        auditService.logAction(null, active ? "STUDENT_ACTIVATED" : "STUDENT_DEACTIVATED",
                "STUDENT", String.valueOf(saved.getId()),
                prev, active ? "ACTIVE" : "INACTIVE", adminEmail, UserRole.ADMIN.name(), ip,
                "Changed status for " + saved.getRegistrationNumber(), null);
        return toDto(saved);
    }

    @Transactional
    public Dtos.StudentResponse updateOwnProfile(Long studentId, Dtos.UpdateStudentProfileRequest req) {
        Student s = getEntity(studentId);
        s.setFullName(req.fullName().trim());
        s.setMobileNumber(req.mobileNumber() == null ? null : req.mobileNumber().trim());
        return toDto(studentRepository.save(s));
    }

    @Transactional
    public void changePassword(Long studentId, String currentPassword, String newPassword) {
        Student s = getEntity(studentId);
        if (!passwordEncoder.matches(currentPassword, s.getPasswordHash())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Current password is incorrect.");
        }
        if (!passwordValidator.isStrong(newPassword)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, passwordValidator.policyMessage());
        }
        if (passwordEncoder.matches(newPassword, s.getPasswordHash())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "New password must be different from your current password.");
        }
        s.setPasswordHash(passwordEncoder.encode(newPassword));
        s.setMustChangePassword(false);
        studentRepository.save(s);
        notifications.notifyPasswordChanged(s);
    }

    public Dtos.StudentResponse toDto(Student s) {
        long count = requestRepository.countByStudentIdAndDeletedFalse(s.getId());
        return new Dtos.StudentResponse(
                s.getId(), s.getRegistrationNumber(), s.getFullName(), s.getEmail(),
                s.getMobileNumber(), s.getDepartment(), s.getCourse(),
                s.getAcademicYear(), s.getAdmissionYear(),
                s.isActive(), s.isMustChangePassword(),
                s.getLastLoginAt(), s.getCreatedAt(), count
        );
    }

    private String generateTempPassword() {
        StringBuilder sb = new StringBuilder(12);
        sb.append("Aa1@");
        for (int i = 0; i < 8; i++) {
            sb.append(TEMP_CHARS.charAt(RANDOM.nextInt(TEMP_CHARS.length())));
        }
        return sb.toString();
    }
}

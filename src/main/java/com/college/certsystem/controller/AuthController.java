package com.college.certsystem.controller;

import com.college.certsystem.config.AppProperties;
import com.college.certsystem.dto.Dtos;
import com.college.certsystem.entity.UserRole;
import com.college.certsystem.repository.StudentRepository;
import com.college.certsystem.security.AuthUserPrincipal;
import com.college.certsystem.security.SecurityUtils;
import com.college.certsystem.service.StudentService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.Map;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthenticationManager authenticationManager;
    private final StudentRepository studentRepository;
    private final StudentService studentService;
    private final AppProperties appProperties;

    public AuthController(AuthenticationManager authenticationManager,
                          StudentRepository studentRepository,
                          StudentService studentService,
                          AppProperties appProperties) {
        this.authenticationManager = authenticationManager;
        this.studentRepository = studentRepository;
        this.studentService = studentService;
        this.appProperties = appProperties;
    }

    @GetMapping("/csrf")
    public Map<String, String> csrf(CsrfToken token) {
        return Map.of("headerName", token.getHeaderName(), "token", token.getToken());
    }

    @GetMapping("/config")
    public Map<String, String> publicConfig() {
        return Map.of(
                "collegeName", appProperties.getCollege().getName(),
                "collegeShortName", appProperties.getCollege().getShortName(),
                "collegeAddress", appProperties.getCollege().getAddress(),
                "collegeEmail", appProperties.getCollege().getEmail(),
                "collegePhone", appProperties.getCollege().getPhone(),
                "collegeAccreditation", appProperties.getCollege().getAccreditation()
        );
    }

    @PostMapping("/login")
    public ResponseEntity<Dtos.UserInfoResponse> login(@Valid @RequestBody Dtos.LoginRequest req,
                                                       HttpServletRequest request,
                                                       HttpServletResponse response) {
        Authentication auth = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(req.email().trim().toLowerCase(), req.password())
        );
        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(auth);
        SecurityContextHolder.setContext(context);

        HttpSession session = request.getSession(true);
        session.setAttribute(HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY, context);

        AuthUserPrincipal principal = (AuthUserPrincipal) auth.getPrincipal();
        if (principal.getRole() == UserRole.STUDENT && principal.getStudentId() != null) {
            studentRepository.findById(principal.getStudentId()).ifPresent(s -> {
                s.setLastLoginAt(Instant.now());
                studentRepository.save(s);
            });
        }
        return ResponseEntity.ok(toUserInfo(principal));
    }

    @PostMapping("/logout")
    public Map<String, String> logout(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        if (session != null) {
            session.invalidate();
        }
        SecurityContextHolder.clearContext();
        return Map.of("message", "Logged out successfully.");
    }

    @GetMapping("/me")
    public Dtos.UserInfoResponse me() {
        AuthUserPrincipal p = SecurityUtils.getCurrentUser();
        boolean mustChange = p.isMustChangePassword();
        if (p.getRole() == UserRole.STUDENT && p.getStudentId() != null) {
            mustChange = studentRepository.findById(p.getStudentId())
                    .map(s -> s.isMustChangePassword()).orElse(false);
        }
        return new Dtos.UserInfoResponse(p.getEmail(), p.getFullName(), p.getRole().name(), p.getStudentId(), mustChange);
    }

    @PostMapping("/change-password")
    public Map<String, String> changePassword(@Valid @RequestBody Dtos.ChangePasswordRequest req) {
        AuthUserPrincipal p = SecurityUtils.getCurrentUser();
        if (p.getRole() != UserRole.STUDENT) {
            throw new IllegalArgumentException("Administrator password is managed securely via application configuration.");
        }
        studentService.changePassword(p.getStudentId(), req.currentPassword(), req.newPassword());
        return Map.of("message", "Password changed successfully.");
    }

    private Dtos.UserInfoResponse toUserInfo(AuthUserPrincipal p) {
        return new Dtos.UserInfoResponse(p.getEmail(), p.getFullName(), p.getRole().name(), p.getStudentId(), p.isMustChangePassword());
    }
}

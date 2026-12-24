package com.college.certsystem.security;

import com.college.certsystem.config.AppProperties;
import com.college.certsystem.entity.Student;
import com.college.certsystem.entity.UserRole;
import com.college.certsystem.repository.StudentRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

@Service
public class CustomUserDetailsService implements UserDetailsService {

    private static final Logger log = LoggerFactory.getLogger(CustomUserDetailsService.class);

    private final AppProperties appProperties;
    private final StudentRepository studentRepository;
    private final PasswordEncoder passwordEncoder;
    private volatile String cachedAdminHash;

    public CustomUserDetailsService(AppProperties appProperties,
                                    StudentRepository studentRepository,
                                    PasswordEncoder passwordEncoder) {
        this.appProperties = appProperties;
        this.studentRepository = studentRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        if (!StringUtils.hasText(username)) {
            throw new UsernameNotFoundException("Email is required");
        }
        String normalized = username.trim().toLowerCase();

        // Single Administrator configured in application.yml
        String adminEmail = appProperties.getAdmin().getEmail();
        if (StringUtils.hasText(adminEmail) && adminEmail.trim().equalsIgnoreCase(normalized)) {
            String adminHash = resolveAdminPasswordHash();
            if (!StringUtils.hasText(adminHash)) {
                log.error("Administrator password is not configured. Set ADMIN_PASSWORD_HASH or ADMIN_PASSWORD.");
                throw new UsernameNotFoundException("Administrator account is not configured");
            }
            return new AuthUserPrincipal(
                    null,
                    adminEmail.trim().toLowerCase(),
                    appProperties.getAdmin().getName(),
                    adminHash,
                    UserRole.ADMIN,
                    true,
                    false
            );
        }

        Student student = studentRepository.findByEmailIgnoreCaseAndDeletedFalse(normalized)
                .orElseThrow(() -> new UsernameNotFoundException("Invalid credentials"));

        return new AuthUserPrincipal(
                student.getId(),
                student.getEmail(),
                student.getFullName(),
                student.getPasswordHash(),
                UserRole.STUDENT,
                student.isActive(),
                student.isMustChangePassword()
        );
    }

    private String resolveAdminPasswordHash() {
        String configuredHash = appProperties.getAdmin().getPasswordHash();
        if (StringUtils.hasText(configuredHash)) {
            return configuredHash.trim();
        }
        String raw = appProperties.getAdmin().getPassword();
        if (StringUtils.hasText(raw)) {
            if (cachedAdminHash == null) {
                synchronized (this) {
                    if (cachedAdminHash == null) {
                        cachedAdminHash = passwordEncoder.encode(raw);
                    }
                }
            }
            return cachedAdminHash;
        }
        return null;
    }
}

package com.college.certsystem.certificate;

import com.college.certsystem.config.AppProperties;
import com.college.certsystem.repository.CertificateRequestRepository;
import com.college.certsystem.repository.IssuedCertificateRepository;
import org.springframework.stereotype.Component;

import java.security.SecureRandom;
import java.time.Year;

@Component
public class CertificateNumberGenerator {

    private static final String ALPHANUM = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    private static final SecureRandom RANDOM = new SecureRandom();

    private final AppProperties appProperties;
    private final CertificateRequestRepository requestRepository;
    private final IssuedCertificateRepository issuedCertificateRepository;

    public CertificateNumberGenerator(AppProperties appProperties,
                                      CertificateRequestRepository requestRepository,
                                      IssuedCertificateRepository issuedCertificateRepository) {
        this.appProperties = appProperties;
        this.requestRepository = requestRepository;
        this.issuedCertificateRepository = issuedCertificateRepository;
    }

    public String nextRequestNumber() {
        String prefix = appProperties.getCertificate().getRequestPrefix();
        int year = Year.now().getValue();
        for (int attempt = 0; attempt < 20; attempt++) {
            String candidate = prefix + "-" + year + "-" + randomCode(6);
            if (!requestRepository.existsByRequestNumber(candidate)) {
                return candidate;
            }
        }
        return prefix + "-" + year + "-" + System.currentTimeMillis();
    }

    public String nextCertificateNumber() {
        String prefix = appProperties.getCertificate().getNumberPrefix();
        int year = Year.now().getValue();
        for (int attempt = 0; attempt < 20; attempt++) {
            String candidate = prefix + "-" + year + "-" + randomCode(6);
            if (!issuedCertificateRepository.existsByCertificateNumber(candidate)) {
                return candidate;
            }
        }
        return prefix + "-" + year + "-" + System.currentTimeMillis();
    }

    private String randomCode(int len) {
        StringBuilder sb = new StringBuilder(len);
        for (int i = 0; i < len; i++) {
            sb.append(ALPHANUM.charAt(RANDOM.nextInt(ALPHANUM.length())));
        }
        return sb.toString();
    }
}

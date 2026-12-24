package com.college.certsystem.signature;

import com.college.certsystem.certificate.FileStorageService;
import com.college.certsystem.config.AppProperties;
import com.college.certsystem.entity.CertificateRequest;
import com.college.certsystem.entity.CertificateSignatory;
import com.college.certsystem.entity.SigningToken;
import com.college.certsystem.repository.SigningTokenRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Base64;
import java.util.Optional;

@Service
public class TokenService {

    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    private final SigningTokenRepository tokenRepository;
    private final AppProperties appProperties;

    public TokenService(SigningTokenRepository tokenRepository, AppProperties appProperties) {
        this.tokenRepository = tokenRepository;
        this.appProperties = appProperties;
    }

    public record IssuedToken(String rawToken, SigningToken entity) {}

    @Transactional
    public IssuedToken issueToken(CertificateRequest request, CertificateSignatory signatory) {
        byte[] bytes = new byte[32];
        SECURE_RANDOM.nextBytes(bytes);
        String rawToken = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        String tokenHash = FileStorageService.sha256Hex(rawToken);

        SigningToken token = new SigningToken();
        token.setRequest(request);
        token.setSignatory(signatory);
        token.setTokenHash(tokenHash);
        token.setExpiresAt(Instant.now().plus(appProperties.getSigning().getTokenExpiryHours(), ChronoUnit.HOURS));
        token.setInvalidated(false);
        SigningToken saved = tokenRepository.save(token);
        return new IssuedToken(rawToken, saved);
    }

    public Optional<SigningToken> findByRawToken(String rawToken) {
        if (rawToken == null || rawToken.isBlank()) return Optional.empty();
        return tokenRepository.findByTokenHash(FileStorageService.sha256Hex(rawToken.trim()));
    }

    @Transactional
    public Optional<SigningToken> findByRawTokenForUpdate(String rawToken) {
        if (rawToken == null || rawToken.isBlank()) return Optional.empty();
        return tokenRepository.findByTokenHashForUpdate(FileStorageService.sha256Hex(rawToken.trim()));
    }

    @Transactional
    public void invalidateUnusedTokens(Long requestId, String reason) {
        tokenRepository.invalidateUnusedTokensForRequest(requestId, reason);
    }
}

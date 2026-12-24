package com.college.certsystem.repository;

import com.college.certsystem.entity.SigningToken;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface SigningTokenRepository extends JpaRepository<SigningToken, Long> {

    Optional<SigningToken> findByTokenHash(String tokenHash);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT t FROM SigningToken t WHERE t.tokenHash = :tokenHash")
    Optional<SigningToken> findByTokenHashForUpdate(@Param("tokenHash") String tokenHash);

    List<SigningToken> findByRequestIdAndInvalidatedFalseAndUsedAtIsNull(Long requestId);

    @Modifying
    @Query("UPDATE SigningToken t SET t.invalidated = true, t.invalidatedReason = :reason WHERE t.request.id = :requestId AND t.invalidated = false AND t.usedAt IS NULL")
    int invalidateUnusedTokensForRequest(@Param("requestId") Long requestId, @Param("reason") String reason);

    @Modifying
    @Query("UPDATE SigningToken t SET t.invalidated = true, t.invalidatedReason = 'Expired' WHERE t.invalidated = false AND t.usedAt IS NULL AND t.expiresAt < :now")
    int invalidateExpiredTokens(@Param("now") Instant now);
}

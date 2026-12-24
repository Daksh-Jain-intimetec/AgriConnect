package com.agriconnect.otp.persistence;

import java.time.LocalDateTime;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface OtpChallengeJpaRepository extends JpaRepository<OtpChallengeEntity, Long> {
    Optional<OtpChallengeEntity> findFirstByUserIdAndPurposeOrderByCreatedAtDescIdDesc(Long userId,
                                                                                        String purpose);

    int countByUserIdAndPurposeAndCreatedAtGreaterThanEqual(Long userId, String purpose, LocalDateTime since);
}

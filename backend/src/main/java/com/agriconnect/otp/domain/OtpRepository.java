package com.agriconnect.otp.domain;

import java.time.Instant;
import java.util.Optional;

public interface OtpRepository {

    Optional<OtpChallenge> latest(long userId, OtpPurpose purpose);

    int countIssuedSince(long userId, OtpPurpose purpose, Instant since);

    OtpChallenge save(OtpChallenge challenge);
}

package com.agriconnect.otp.application;

import com.agriconnect.identity.security.SecurityProperties;
import com.agriconnect.otp.domain.OtpCodes;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OtpConfig {

    /** The hashing key is derived from the JWT secret, so there is no extra secret to manage. */
    @Bean
    public OtpCodes otpCodes(SecurityProperties security) throws NoSuchAlgorithmException {
        byte[] key = MessageDigest.getInstance("SHA-256")
                .digest(("agriconnect-otp:" + security.jwtSecret()).getBytes(StandardCharsets.UTF_8));
        return new OtpCodes(key);
    }
}

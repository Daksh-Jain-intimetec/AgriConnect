package com.agriconnect.otp.domain;

import java.nio.charset.StandardCharsets;
import java.security.InvalidKeyException;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.random.RandomGenerator;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

/** Six-digit codes and their HMAC-SHA256 hashes. The hash is bound to the user, so a stolen hash is not reusable. */
public final class OtpCodes {

    public static final int LENGTH = 6;

    private final byte[] key;

    public OtpCodes(byte[] key) {
        if (key == null || key.length < 32) {
            throw new IllegalArgumentException("The OTP key needs at least 32 bytes");
        }
        this.key = key.clone();
    }

    public static String generate(RandomGenerator random) {
        return String.format("%06d", random.nextInt(1_000_000));
    }

    public static boolean looksValid(String code) {
        return code != null && code.trim().matches("\\d{" + LENGTH + "}");
    }

    public String hash(long userId, String code) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(key, "HmacSHA256"));
            byte[] digest = mac.doFinal((userId + ":" + code.trim()).getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException | InvalidKeyException e) {
            throw new IllegalStateException("HMAC-SHA256 unavailable", e);
        }
    }

    /** Constant-time comparison so response timing does not reveal how much of a code was right. */
    public static boolean sameHash(String a, String b) {
        return a != null && b != null && MessageDigest.isEqual(a.getBytes(StandardCharsets.US_ASCII),
                b.getBytes(StandardCharsets.US_ASCII));
    }

    /** "98******21" style masking for messages and logs. */
    public static String mask(String mobile) {
        if (mobile == null || mobile.length() < 4) {
            return "******";
        }
        return mobile.substring(0, 2) + "*".repeat(mobile.length() - 4) + mobile.substring(mobile.length() - 2);
    }
}

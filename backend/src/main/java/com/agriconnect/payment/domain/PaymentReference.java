package com.agriconnect.payment.domain;

import java.util.random.RandomGenerator;

/**
 * Payment references (PAY-XXXXXXXXXX) and simulated transaction references (SIM-XXXXXXXXXXXX). Random, without
 * 0/O or 1/I, so they can be read out over the phone. Uniqueness is guaranteed by the database.
 */
public final class PaymentReference {

    private static final String ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    private static final int PAYMENT_LENGTH = 10;
    private static final int TRANSACTION_LENGTH = 12;

    private PaymentReference() {
    }

    public static String payment(RandomGenerator random) {
        return "PAY-" + randomPart(random, PAYMENT_LENGTH);
    }

    public static String simulatedTransaction(RandomGenerator random) {
        return "SIM-" + randomPart(random, TRANSACTION_LENGTH);
    }

    private static String randomPart(RandomGenerator random, int length) {
        StringBuilder sb = new StringBuilder(length);
        for (int i = 0; i < length; i++) {
            sb.append(ALPHABET.charAt(random.nextInt(ALPHABET.length())));
        }
        return sb.toString();
    }
}

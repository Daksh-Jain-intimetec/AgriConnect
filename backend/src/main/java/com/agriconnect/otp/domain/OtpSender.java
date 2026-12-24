package com.agriconnect.otp.domain;

/** Delivers a code to a mobile number. The default sender only simulates an SMS (see SimulatedSmsSender). */
public interface OtpSender {

    void send(String mobile, String code, int validMinutes);
}

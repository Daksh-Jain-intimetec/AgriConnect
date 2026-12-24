package com.agriconnect.otp.persistence;

import com.agriconnect.otp.domain.OtpCodes;
import com.agriconnect.otp.domain.OtpSender;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * Stands in for an SMS gateway, like the simulated payment provider. It writes the code to the back-end log so a
 * tester can read it. Replace this bean with a real gateway before going live; nothing else needs to change.
 */
@Component
public class SimulatedSmsSender implements OtpSender {

    private static final Logger log = LoggerFactory.getLogger(SimulatedSmsSender.class);

    @Override
    public void send(String mobile, String code, int validMinutes) {
        log.info("[Simulated SMS to {}] AgriConnect code {} (valid {} min)", OtpCodes.mask(mobile), code, validMinutes);
    }
}

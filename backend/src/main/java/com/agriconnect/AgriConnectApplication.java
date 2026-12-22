package com.agriconnect;

import java.util.TimeZone;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class AgriConnectApplication {

    /** Business time zone. Slot times, "today" and cancellation cut-offs are all India time. */
    static final String DEFAULT_TIME_ZONE = "Asia/Kolkata";

    public static void main(String[] args) {
        // Pin the JVM to the business time zone so a server running in UTC reads slot times and dates exactly as
        // stored, the same as one running in India. AGRICONNECT_TIME_ZONE overrides it if ever needed.
        String zone = System.getenv().getOrDefault("AGRICONNECT_TIME_ZONE", DEFAULT_TIME_ZONE);
        TimeZone.setDefault(TimeZone.getTimeZone(zone));
        SpringApplication.run(AgriConnectApplication.class, args);
    }
}

package com.agriconnect.shared.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

/** Turns on scheduled jobs, such as the nightly AI gate count (FR-12.8). */
@Configuration
@EnableScheduling
public class SchedulingConfig {
}

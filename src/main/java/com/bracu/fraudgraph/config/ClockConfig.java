package com.bracu.fraudgraph.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;
import java.time.ZoneId;

/**
 * One shared clock set to Bangladesh time. Services ask this clock for "now",
 * so tests can replace it with a fixed time.
 */
@Configuration
public class ClockConfig {

    public static final ZoneId BANGLADESH = ZoneId.of("Asia/Dhaka");

    @Bean
    public Clock clock() {
        return Clock.system(BANGLADESH);
    }
}

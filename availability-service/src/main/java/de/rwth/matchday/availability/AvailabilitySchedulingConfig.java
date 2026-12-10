package de.rwth.matchday.availability;

import java.time.Clock;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

@Configuration
public class AvailabilitySchedulingConfig {

    @Bean
    public Clock systemClock() {
        return Clock.systemUTC();
    }

    @Configuration
    @EnableScheduling
    @ConditionalOnProperty(name = "availability.deadline.enabled", havingValue = "true", matchIfMissing = true)
    static class SchedulingActivation {}
}
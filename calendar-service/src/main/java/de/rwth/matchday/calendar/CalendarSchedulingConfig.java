package de.rwth.matchday.calendar;

import java.time.Clock;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

@Configuration
public class CalendarSchedulingConfig {

    @Bean
    public Clock systemClock() {
        return Clock.systemUTC();
    }

    @Configuration
    @EnableScheduling
    @ConditionalOnProperty(name = "calendar.reminder.enabled", havingValue = "true", matchIfMissing = true)
    static class SchedulingActivation {}
}
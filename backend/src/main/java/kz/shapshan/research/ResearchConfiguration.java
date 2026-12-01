package kz.shapshan.research;

import org.springframework.context.annotation.*;
import org.springframework.scheduling.annotation.EnableScheduling;

import java.time.Clock;

@Configuration
@EnableScheduling
public class ResearchConfiguration {
    @Bean
    public Clock researchClock() {
        return Clock.systemUTC();
    }
}

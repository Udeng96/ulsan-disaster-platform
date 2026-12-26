package com.eseict.ulsan.owlweb.ingest;

import java.time.Clock;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class CollectorHealthConfiguration {
    @Bean
    CollectorHealth collectorHealth() {
        return new CollectorHealth(Clock.systemUTC());
    }
}

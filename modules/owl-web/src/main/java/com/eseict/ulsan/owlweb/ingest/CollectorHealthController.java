package com.eseict.ulsan.owlweb.ingest;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/** Opt-in public demo; no source addresses, credentials, event payloads or error messages. */
@RestController
@ConditionalOnProperty(name = "portfolio.collector-health.enabled", havingValue = "true")
public class CollectorHealthController {
    private final CollectorHealth health;

    public CollectorHealthController(CollectorHealth health) { this.health = health; }

    @GetMapping("/collector-health")
    public CollectorHealth.Report report() { return health.current(); }
}

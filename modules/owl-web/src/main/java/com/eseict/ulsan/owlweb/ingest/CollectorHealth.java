package com.eseict.ulsan.owlweb.ingest;

import java.time.Clock;
import java.time.Instant;
import java.util.Objects;

/** Public portfolio implementation: atomically expose collector liveness, not event count. */
public final class CollectorHealth {
    public enum State { UNCHECKED, AVAILABLE, UNAVAILABLE }
    public record Report(State state, Instant changedAt, Instant checkedAt) {}

    private final Clock clock;
    private volatile Report report = new Report(State.UNCHECKED, null, null);

    public CollectorHealth(Clock clock) {
        this.clock = Objects.requireNonNull(clock);
    }

    public synchronized void record(boolean reachable) {
        var next = reachable ? State.AVAILABLE : State.UNAVAILABLE;
        var previous = report;
        Instant checked = clock.instant();
        Instant changed = previous.state() == next ? previous.changedAt() : checked;
        report = new Report(next, changed, checked);
    }

    public Report current() { return report; }
}

package com.eseict.ulsan.owlweb.ingest;

import java.time.*;
import static com.eseict.ulsan.owlweb.ingest.CollectorHealth.State.*;

public final class CollectorHealthChecks {
    private static final class TestClock extends Clock {
        Instant now = Instant.parse("2020-01-01T00:00:00Z");
        public ZoneId getZone() { return ZoneOffset.UTC; }
        public Clock withZone(ZoneId zone) { return Clock.fixed(now, zone); }
        public Instant instant() { return now; }
        void advance() { now = now.plusSeconds(7); }
    }
    private static void check(boolean value, String message) {
        if (!value) throw new AssertionError(message);
    }
    public static void main(String[] args) {
        var clock = new TestClock();
        var tracker = new CollectorHealth(clock);
        check(tracker.current().state() == UNCHECKED && tracker.current().checkedAt() == null, "initial");
        tracker.record(true);
        var first = tracker.current();
        check(first.state() == AVAILABLE && first.changedAt().equals(clock.now), "success");
        clock.advance();
        tracker.record(true);
        check(tracker.current().changedAt().equals(first.changedAt()), "same-state transition time");
        check(tracker.current().checkedAt().equals(clock.now), "latest check");
        clock.advance();
        tracker.record(false);
        check(tracker.current().state() == UNAVAILABLE && tracker.current().changedAt().equals(clock.now), "failure");
        clock.advance();
        tracker.record(true);
        check(tracker.current().state() == AVAILABLE && tracker.current().changedAt().equals(clock.now), "recovery");
        System.out.println("CollectorHealth: 6 checks passed");
    }
}

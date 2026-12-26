package com.eseict.ulsan.owlweb.ingest;

import java.time.OffsetDateTime;
import java.time.temporal.ChronoUnit;
import org.springframework.stereotype.Component;

/**
 * owl 연결 상태 보관 — {@code GET /owl/status} 가 읽는다.
 *
 * <p>{@link OwlEventPoller} 가 owl 에 물어볼 때마다 {@link #record(boolean)} 로 남긴다.
 * 폴링이 꺼져 있거나({@code owl.collect.enabled=false}) 아직 한 번도 안 물어봤으면 전부 null.
 * 폴링 스레드가 쓰고 요청 스레드가 읽으므로 한 덩어리(불변 Snapshot)로 바꿔 끼운다.
 */
@Component
public class OwlConnectionStatus {

    /** connected = 지금 연결 상태, since = 그 상태로 바뀐 시각, lastCheckAt = 마지막으로 물어본 시각. */
    public record Snapshot(Boolean connected, OffsetDateTime since, OffsetDateTime lastCheckAt) {}

    private volatile Snapshot snapshot = new Snapshot(null, null, null);

    void record(boolean connected) {
        OffsetDateTime now = OffsetDateTime.now().truncatedTo(ChronoUnit.SECONDS);
        Snapshot prev = snapshot;
        OffsetDateTime since = Boolean.valueOf(connected).equals(prev.connected()) ? prev.since() : now;
        snapshot = new Snapshot(connected, since, now);
    }

    public Snapshot snapshot() {
        return snapshot;
    }
}

package com.eseict.ulsan.server.service;

import com.eseict.ulsan.server.domain.Snapshot;
import java.time.Instant;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class RestartedAtTest {

    @Test void 읽은_시각에서_가동_시간을_뺀다() {
        Instant read = Instant.parse("2000-01-04T05:00:30Z");
        Snapshot s = new Snapshot(read, read, "SSH", 2.5, null, null, null, null, null);
        assertThat(ServerService.restartedAt(s)).isEqualTo(Instant.parse("2000-01-01T17:00:00Z"));
        assertThat(ServerService.restartedAt(new Snapshot(read, read, "SSH", null, null, null, null, null, null))).isNull();
        assertThat(ServerService.restartedAt(null)).isNull();
    }
}

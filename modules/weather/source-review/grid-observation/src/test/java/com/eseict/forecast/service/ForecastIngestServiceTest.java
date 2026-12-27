package com.eseict.forecast.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.eseict.common.domain.Location;
import com.eseict.forecast.api.ForecastClient;
import com.eseict.forecast.api.ForecastItem;
import com.eseict.forecast.domain.ShortForecast;
import com.eseict.forecast.repository.ObservationRepository;
import com.eseict.forecast.repository.PredictionRepository;
import com.eseict.forecast.repository.ShortForecastRepository;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.transaction.PlatformTransactionManager;

class ForecastIngestServiceTest {

    private static final OffsetDateTime T06 = OffsetDateTime.parse("2026-11-11T06:00:00+09:00");
    private static final OffsetDateTime T15 = OffsetDateTime.parse("2026-11-11T15:00:00+09:00");
    private static final OffsetDateTime BASE11 = OffsetDateTime.parse("2026-11-11T11:00:00+09:00");

    private final ForecastClient client = mock(ForecastClient.class);
    private final ShortForecastRepository shortRepo = mock(ShortForecastRepository.class);
    private final Location loc = new Location("Sample", new BigDecimal("0.0"), new BigDecimal("0.0"), 10, 20, null, null);
    private ForecastIngestService service;
    private ShortForecast row06;
    private ShortForecast row15;

    @BeforeEach
    void setUp() {
        service = new ForecastIngestService(client, mock(ObservationRepository.class), mock(PredictionRepository.class),
                shortRepo, mock(PlatformTransactionManager.class));
        row06 = row(T06);
        row15 = row(T15);
        when(shortRepo.findByLocationIdAndForecastAt(any(), eq(T06))).thenReturn(Optional.of(row06));
        when(shortRepo.findByLocationIdAndForecastAt(any(), eq(T15))).thenReturn(Optional.of(row15));
        when(client.fetchShort(anyInt(), anyInt(), any())).thenReturn(List.of(
                new ForecastItem("20261111", "0200", "TMN", "20261111", "0600", "5.0"),
                new ForecastItem("20261111", "0200", "TMX", "20261111", "1500", "18.0"),
                new ForecastItem("20261111", "0200", "TMN", "20261112", "0600", "6.0"),
                new ForecastItem("20261111", "0200", "TMP", "20261111", "1500", "17")));
    }

    /** 11시 발표로 받은 줄 (TMX·TMN 없음) */
    private static ShortForecast row(OffsetDateTime at) {
        ShortForecast r = new ShortForecast(1L, at);
        r.update(BASE11, new BigDecimal("16"), 1, 0, 0, new BigDecimal("50"), "강수없음", new BigDecimal("2"), BASE11);
        return r;
    }

    @Test
    void 오늘_02시_발표로_오늘_최고최저만_채우고_다른_칸은_그대로() {
        service.fillTodayExtremes(loc, LocalDateTime.of(2026, 11, 11, 11, 50));

        verify(client).fetchShort(10, 20, LocalDateTime.of(2026, 11, 11, 2, 0));
        assertThat(row06.getTmnC()).isEqualByComparingTo("5.0");
        assertThat(row15.getTmxC()).isEqualByComparingTo("18.0");
        assertThat(row15.getTmnC()).isNull();
        assertThat(row15.getBaseAt()).isEqualTo(BASE11);
        assertThat(row15.getTemperatureC()).isEqualByComparingTo("16");
    }

    @Test
    void 하루에_한_번만_받는다() {
        service.fillTodayExtremes(loc, LocalDateTime.of(2026, 11, 11, 11, 50));
        service.fillTodayExtremes(loc, LocalDateTime.of(2026, 11, 11, 14, 20));

        verify(client, times(1)).fetchShort(anyInt(), anyInt(), any());
    }

    @Test
    void 오늘_02시_발표가_나오기_전엔_부르지_않는다() {
        service.fillTodayExtremes(loc, LocalDateTime.of(2026, 11, 11, 1, 30));

        verify(client, never()).fetchShort(anyInt(), anyInt(), any());
    }

    @Test
    void 받기에_실패하면_다음에_다시() {
        when(client.fetchShort(anyInt(), anyInt(), any())).thenReturn(List.of());
        service.fillTodayExtremes(loc, LocalDateTime.of(2026, 11, 11, 11, 50));
        service.fillTodayExtremes(loc, LocalDateTime.of(2026, 11, 11, 12, 0));

        verify(client, times(2)).fetchShort(anyInt(), anyInt(), any());
    }
}

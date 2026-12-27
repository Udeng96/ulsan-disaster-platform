package com.eseict.forecast.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import org.junit.jupiter.api.Test;

class ShortForecastTest {

    @Test
    void 일최고최저는_빈값으로_덮어쓰지_않는다() {
        ShortForecast row = new ShortForecast(1L, OffsetDateTime.parse("2026-11-11T15:00:00+09:00"));
        row.updateExtremes(new BigDecimal("18.0"), new BigDecimal("5.0"));

        row.updateExtremes(null, null);   // TMX·TMN 이 없는 다음 발표

        assertThat(row.getTmxC()).isEqualByComparingTo("18.0");
        assertThat(row.getTmnC()).isEqualByComparingTo("5.0");
    }

    @Test
    void 온_값만_바꾼다() {
        ShortForecast row = new ShortForecast(1L, OffsetDateTime.parse("2026-11-11T15:00:00+09:00"));
        row.updateExtremes(new BigDecimal("18.0"), new BigDecimal("5.0"));

        row.updateExtremes(new BigDecimal("19.0"), null);

        assertThat(row.getTmxC()).isEqualByComparingTo("19.0");
        assertThat(row.getTmnC()).isEqualByComparingTo("5.0");
    }
}

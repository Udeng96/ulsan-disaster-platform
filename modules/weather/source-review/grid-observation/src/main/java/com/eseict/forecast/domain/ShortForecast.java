package com.eseict.forecast.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

/**
 * KMA 단기예보 — 예보 시각마다 1행 (가장 최근 발표 값).
 * 새 발표가 오면 {@link #update} 로 덮어쓴다.
 */
@Entity
@Table(
        name = "short_forecast",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_short_forecast_loc_time",
                columnNames = {"location_id", "forecast_at"}
        )
)
public class ShortForecast {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "location_id", nullable = false)
    private Long locationId;

    @Column(name = "forecast_at", nullable = false)
    private OffsetDateTime forecastAt;

    @Column(name = "base_at", nullable = false)
    private OffsetDateTime baseAt;

    @Column(name = "temperature_c", precision = 5, scale = 2)
    private BigDecimal temperatureC;   // TMP

    @Column(name = "sky_code")
    private Integer skyCode;           // 1=맑음 3=구름많음 4=흐림

    @Column(name = "pty_code")
    private Integer ptyCode;           // 0=없음 1=비 2=비/눈 3=눈 4=소나기

    @Column(name = "pop_pct")
    private Integer popPct;            // 강수확률

    @Column(name = "humidity_pct", precision = 5, scale = 2)
    private BigDecimal humidityPct;    // REH

    @Column(name = "rainfall_raw", length = 32)
    private String rainfallRaw;        // PCP 원문

    @Column(name = "wind_speed_ms", precision = 5, scale = 2)
    private BigDecimal windSpeedMs;    // WSD

    @Column(name = "fetched_at", nullable = false)
    private OffsetDateTime fetchedAt;

    @Column(name = "tmx_c", precision = 5, scale = 2)
    private BigDecimal tmxC;           // TMX 일 최고기온 (15시 줄에만)

    @Column(name = "tmn_c", precision = 5, scale = 2)
    private BigDecimal tmnC;           // TMN 일 최저기온 (06시 줄에만)

    protected ShortForecast() {
    }

    public ShortForecast(Long locationId, OffsetDateTime forecastAt) {
        this.locationId = locationId;
        this.forecastAt = forecastAt;
    }

    public void update(OffsetDateTime baseAt, BigDecimal temperatureC, Integer skyCode, Integer ptyCode,
                       Integer popPct, BigDecimal humidityPct, String rainfallRaw, BigDecimal windSpeedMs,
                       OffsetDateTime fetchedAt) {
        this.baseAt = baseAt;
        this.temperatureC = temperatureC;
        this.skyCode = skyCode;
        this.ptyCode = ptyCode;
        this.popPct = popPct;
        this.humidityPct = humidityPct;
        this.rainfallRaw = rainfallRaw;
        this.windSpeedMs = windSpeedMs;
        this.fetchedAt = fetchedAt;
    }

    /** 일 최고·최저 — 값이 온 것만 바꾼다. 발표마다 TMX·TMN 이 있다 없다 해서, 없다고 지우면 받은 값이 사라진다 */
    public void updateExtremes(BigDecimal tmxC, BigDecimal tmnC) {
        if (tmxC != null) this.tmxC = tmxC;
        if (tmnC != null) this.tmnC = tmnC;
    }

    public Long getId() { return id; }
    public Long getLocationId() { return locationId; }
    public OffsetDateTime getForecastAt() { return forecastAt; }
    public OffsetDateTime getBaseAt() { return baseAt; }
    public BigDecimal getTemperatureC() { return temperatureC; }
    public Integer getSkyCode() { return skyCode; }
    public Integer getPtyCode() { return ptyCode; }
    public Integer getPopPct() { return popPct; }
    public BigDecimal getHumidityPct() { return humidityPct; }
    public String getRainfallRaw() { return rainfallRaw; }
    public BigDecimal getWindSpeedMs() { return windSpeedMs; }
    public BigDecimal getTmxC() { return tmxC; }
    public BigDecimal getTmnC() { return tmnC; }
    public OffsetDateTime getFetchedAt() { return fetchedAt; }
}

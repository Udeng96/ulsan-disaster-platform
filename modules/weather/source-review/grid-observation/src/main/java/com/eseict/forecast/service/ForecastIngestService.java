package com.eseict.forecast.service;

import com.eseict.common.domain.Location;
import com.eseict.forecast.api.ForecastBaseTime;
import com.eseict.forecast.api.ForecastClient;
import com.eseict.forecast.api.ForecastItem;
import com.eseict.forecast.domain.Observation;
import com.eseict.forecast.domain.Prediction;
import com.eseict.forecast.domain.ShortForecast;
import com.eseict.forecast.repository.ObservationRepository;
import com.eseict.forecast.repository.PredictionRepository;
import com.eseict.forecast.repository.ShortForecastRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class ForecastIngestService {

    private static final Logger log = LoggerFactory.getLogger(ForecastIngestService.class);
    private static final ZoneId KST = ZoneId.of("Asia/Seoul");
    private static final DateTimeFormatter DT_FMT = DateTimeFormatter.ofPattern("yyyyMMddHHmm");

    private final ForecastClient client;
    private final ObservationRepository observationRepo;
    private final PredictionRepository predictionRepo;
    private final ShortForecastRepository shortRepo;
    private final TransactionTemplate tx;
    /** 오늘 TMX·TMN 을 02시 발표로 채운 날 — 하루 한 번만 다시 받는다 */
    private volatile LocalDate extremesFilledFor;

    public ForecastIngestService(ForecastClient client,
                                 ObservationRepository observationRepo,
                                 PredictionRepository predictionRepo,
                                 ShortForecastRepository shortRepo,
                                 PlatformTransactionManager txManager) {
        this.client = client;
        this.observationRepo = observationRepo;
        this.predictionRepo = predictionRepo;
        this.shortRepo = shortRepo;
        this.tx = new TransactionTemplate(txManager);
    }

    /**
     * 초단기실황 1회 호출 → 1행 저장.
     * 기상청은 같은 정시 값을 10분마다 고쳐 주므로 이미 있으면 덮어쓴다.
     * 반환: 새로 넣은 행 수 (덮어쓰기는 0).
     */
    public int ingestObservation(Location location) {
        LocalDateTime baseKst = ForecastBaseTime.currentObservationBase(LocalDateTime.now(KST));
        // 외부 호출은 트랜잭션 밖에서 (DB 연결을 잡고 기다리지 않게)
        List<ForecastItem> items = client.fetchObservation(location.getGridNx(), location.getGridNy(), baseKst);
        if (items.isEmpty()) {
            log.debug("Observation NODATA location={} base={}", location.getName(), baseKst);
            return 0;
        }

        OffsetDateTime observedAt = baseKst.atZone(KST).toOffsetDateTime();
        Map<String, String> byCategory = new HashMap<>();
        for (ForecastItem it : items) byCategory.put(it.category(), it.value());

        BigDecimal temperature = ValueParser.parseDecimal(byCategory.get("T1H"));
        BigDecimal humidity = ValueParser.parseDecimal(byCategory.get("REH"));
        BigDecimal rainfall = ValueParser.parseRainfall(byCategory.get("RN1"));
        BigDecimal windSpeed = ValueParser.parseDecimal(byCategory.get("WSD"));
        BigDecimal windDirection = ValueParser.parseDecimal(byCategory.get("VEC"));
        Integer pty = ValueParser.parseInt(byCategory.get("PTY"));
        OffsetDateTime now = OffsetDateTime.now();

        Integer saved = tx.execute(status -> {
            Observation existing = observationRepo
                    .findByLocationIdAndObservedAt(location.getId(), observedAt).orElse(null);
            if (existing != null) {
                existing.update(temperature, humidity, rainfall, windSpeed, windDirection, pty, now);
                return 0;
            }
            observationRepo.save(new Observation(location.getId(), observedAt,
                    temperature, humidity, rainfall, windSpeed, windDirection, pty, now));
            return 1;
        });
        return saved == null ? 0 : saved;
    }

    /** 초단기예보 1회 호출 → N개 미래시각 × 카테고리 → 없는 (base, 시각) 만 저장. */
    public int ingestPrediction(Location location) {
        LocalDateTime baseKst = ForecastBaseTime.currentPredictionBase(LocalDateTime.now(KST));
        List<ForecastItem> items = client.fetchPrediction(location.getGridNx(), location.getGridNy(), baseKst);
        if (items.isEmpty()) {
            log.debug("Prediction NODATA location={} base={}", location.getName(), baseKst);
            return 0;
        }

        OffsetDateTime baseAt = baseKst.atZone(KST).toOffsetDateTime();

        // (valueDate+valueTime) → category → value 로 그룹핑
        Map<String, Map<String, String>> groupedByForecastTime = new LinkedHashMap<>();
        for (ForecastItem it : items) {
            String key = it.valueDate() + it.valueTime();
            groupedByForecastTime
                    .computeIfAbsent(key, k -> new HashMap<>())
                    .put(it.category(), it.value());
        }

        OffsetDateTime now = OffsetDateTime.now();
        Integer saved = tx.execute(status -> {
            int count = 0;
            for (Map.Entry<String, Map<String, String>> entry : groupedByForecastTime.entrySet()) {
                LocalDateTime fcstLdt = LocalDateTime.parse(entry.getKey(), DT_FMT);
                OffsetDateTime forecastAt = fcstLdt.atZone(KST).toOffsetDateTime();

                if (predictionRepo.existsByLocationIdAndBaseAtAndForecastAt(
                        location.getId(), baseAt, forecastAt)) {
                    continue;
                }

                Map<String, String> cats = entry.getValue();
                BigDecimal rainfall = ValueParser.parseRainfall(cats.get("RN1"));

                Prediction p = new Prediction(
                        location.getId(),
                        baseAt, forecastAt,
                        ValueParser.parseInt(cats.get("SKY")),
                        ValueParser.parseInt(cats.get("PTY")),
                        ValueParser.parseDecimal(cats.get("T1H")),
                        ValueParser.parseDecimal(cats.get("REH")),
                        rainfall,
                        cats.get("RN1"),
                        ValueParser.parseDecimal(cats.get("WSD")),
                        ValueParser.parseDecimal(cats.get("VEC")),
                        now
                );
                predictionRepo.save(p);
                count++;
            }
            return count;
        });
        log.debug("Prediction location={} base={} new={} (총 {} 시각)",
                location.getName(), baseAt, saved, groupedByForecastTime.size());
        return saved == null ? 0 : saved;
    }

    /**
     * 단기예보 1회 호출 → 예보 시각마다 최신 발표 값으로 저장 (있으면 덮어씀).
     * 이 발표를 이미 받았으면 부르지 않는다.
     * 반환: 새로 넣은 예보 시각 수 (덮어쓰기는 세지 않음).
     */
    public int ingestShort(Location location) {
        fillTodayExtremes(location, LocalDateTime.now(KST));
        LocalDateTime baseKst = ForecastBaseTime.currentShortBase(LocalDateTime.now(KST));
        OffsetDateTime baseAt = baseKst.atZone(KST).toOffsetDateTime();
        if (shortRepo.existsByLocationIdAndBaseAt(location.getId(), baseAt)) return 0;

        List<ForecastItem> items = client.fetchShort(location.getGridNx(), location.getGridNy(), baseKst);
        if (items.isEmpty()) {
            log.debug("Short forecast NODATA location={} base={}", location.getName(), baseKst);
            return 0;
        }

        Map<String, Map<String, String>> grouped = new LinkedHashMap<>();
        for (ForecastItem it : items) {
            grouped.computeIfAbsent(it.valueDate() + it.valueTime(), k -> new HashMap<>())
                    .put(it.category(), it.value());
        }

        OffsetDateTime now = OffsetDateTime.now();
        Integer saved = tx.execute(status -> {
            int count = 0;
            for (Map.Entry<String, Map<String, String>> entry : grouped.entrySet()) {
                OffsetDateTime forecastAt = LocalDateTime.parse(entry.getKey(), DT_FMT).atZone(KST).toOffsetDateTime();
                Map<String, String> cats = entry.getValue();
                ShortForecast row = shortRepo.findByLocationIdAndForecastAt(location.getId(), forecastAt).orElse(null);
                if (row == null) {
                    row = new ShortForecast(location.getId(), forecastAt);
                    count++;
                } else if (row.getBaseAt().isAfter(baseAt)) {
                    continue;   // 더 새 발표가 이미 있음
                }
                row.update(baseAt,
                        ValueParser.parseDecimal(cats.get("TMP")),
                        ValueParser.parseInt(cats.get("SKY")),
                        ValueParser.parseInt(cats.get("PTY")),
                        ValueParser.parseInt(cats.get("POP")),
                        ValueParser.parseDecimal(cats.get("REH")),
                        cats.get("PCP"),
                        ValueParser.parseDecimal(cats.get("WSD")),
                        now);
                row.updateExtremes(ValueParser.parseDecimal(cats.get("TMX")), ValueParser.parseDecimal(cats.get("TMN")));
                shortRepo.save(row);
            }
            return count;
        });
        return saved == null ? 0 : saved;
    }

    /**
     * 오늘 최저(TMN, 06시 줄)는 02시 발표에만, 최고(TMX, 15시 줄)는 02~11시 발표에만 온다.
     * 켜진 뒤·날짜가 바뀐 뒤 처음 한 번(02:10 이후), 오늘 02시 발표를 받아 오늘 줄의 TMX·TMN 만 채운다.
     * 다른 칸(기온 등)·base_at 은 건드리지 않아 최신 발표 값이 그대로다. 받기에 실패하면 다음 수집 때 다시.
     */
    void fillTodayExtremes(Location location, LocalDateTime nowKst) {
        LocalDate today = nowKst.toLocalDate();
        if (today.equals(extremesFilledFor) || nowKst.isBefore(today.atTime(2, 10))) return;
        List<ForecastItem> items = client.fetchShort(location.getGridNx(), location.getGridNy(), today.atTime(2, 0));
        if (items.isEmpty()) return;
        String day = today.format(DateTimeFormatter.BASIC_ISO_DATE);
        tx.executeWithoutResult(status -> {
            for (ForecastItem it : items) {
                boolean tmx = "TMX".equals(it.category());
                boolean tmn = "TMN".equals(it.category());
                if ((!tmx && !tmn) || !day.equals(it.valueDate())) continue;
                OffsetDateTime at = LocalDateTime.parse(it.valueDate() + it.valueTime(), DT_FMT).atZone(KST).toOffsetDateTime();
                BigDecimal v = ValueParser.parseDecimal(it.value());
                shortRepo.findByLocationIdAndForecastAt(location.getId(), at).ifPresent(row -> {
                    row.updateExtremes(tmx ? v : null, tmn ? v : null);
                    shortRepo.save(row);
                });
            }
        });
        extremesFilledFor = today;
        log.info("[단기예보] 오늘 최고·최저 채움 location={}", location.getName());
    }
}

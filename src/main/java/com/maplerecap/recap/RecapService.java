package com.maplerecap.recap;

import com.maplerecap.config.RecapProperties;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.json.JsonMapper;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Service
public class RecapService {

    /** 2023-12-31 기준점이 필요하므로 2024년부터 리캡을 만들 수 있다. */
    public static final int FIRST_YEAR = 2024;

    private final RecapCollector collector;
    private final RecapAggregator aggregator;
    private final LookFingerprinter lookFingerprinter;
    private final RecapCacheRepository cacheRepository;
    private final RecapProperties properties;
    private final JsonMapper jsonMapper;
    private final Clock clock;

    public RecapService(RecapCollector collector, RecapAggregator aggregator, LookFingerprinter lookFingerprinter,
                        RecapCacheRepository cacheRepository,
                        RecapProperties properties, JsonMapper jsonMapper, Clock clock) {
        this.collector = collector;
        this.aggregator = aggregator;
        this.lookFingerprinter = lookFingerprinter;
        this.cacheRepository = cacheRepository;
        this.properties = properties;
        this.jsonMapper = jsonMapper;
        this.clock = clock;
    }

    @Transactional
    public Recap getRecap(String nickname, int year, boolean refresh) {
        String name = nickname.trim();
        LocalDateTime now = LocalDateTime.now(clock);
        validateYear(year, now.getYear());

        String key = RecapCacheEntry.key(name, year);
        Optional<RecapCacheEntry> cached = cacheRepository.findById(key);
        Instant nowInstant = clock.instant();
        if (!refresh && cached.isPresent() && isFresh(cached.get(), year, now.getYear(), nowInstant)) {
            return jsonMapper.readValue(cached.get().getPayload(), Recap.class);
        }

        List<LocalDate> dates = RecapDates.snapshotDates(year, RecapDates.latestAvailable(now));
        Recap recap = aggregator.aggregate(name, collector.collect(name, year, dates), nowInstant);
        recap = lookFingerprinter.addLookIds(recap);

        String payload = jsonMapper.writeValueAsString(recap);
        cached.ifPresentOrElse(
                entry -> entry.update(payload, nowInstant),
                () -> cacheRepository.save(new RecapCacheEntry(key, payload, nowInstant))
        );
        return recap;
    }

    private boolean isFresh(RecapCacheEntry entry, int year, int currentYear, Instant now) {
        Duration ttl = year < currentYear ? properties.pastYearTtl() : properties.currentYearTtl();
        return entry.getCreatedAt().plus(ttl).isAfter(now);
    }

    private static void validateYear(int year, int currentYear) {
        if (year < FIRST_YEAR || year > currentYear) {
            throw new IllegalArgumentException("year는 " + FIRST_YEAR + "부터 " + currentYear + " 사이여야 합니다.");
        }
    }
}

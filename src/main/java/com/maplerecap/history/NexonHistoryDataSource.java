package com.maplerecap.history;

import com.maplerecap.config.NexonApiProperties;
import com.maplerecap.domain.PotentialEvent;
import com.maplerecap.domain.StarforceEvent;
import com.maplerecap.source.SimpleRateLimiter;
import dev.spiralmoon.maplestory.api.common.MapleStoryApiErrorCode;
import dev.spiralmoon.maplestory.api.common.MapleStoryApiException;
import dev.spiralmoon.maplestory.api.kms.MapleStoryApi;
import dev.spiralmoon.maplestory.api.kms.dto.history.PotentialHistoryDTO;
import dev.spiralmoon.maplestory.api.kms.dto.history.PotentialHistoryResponseDTO;
import dev.spiralmoon.maplestory.api.kms.dto.history.StarforceHistoryDTO;
import dev.spiralmoon.maplestory.api.kms.dto.history.StarforceHistoryResponseDTO;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.function.Supplier;

@Component
public class NexonHistoryDataSource implements HistoryDataSource {

    /** 한 번에 받을 수 있는 최대 건수 */
    private static final int PAGE_SIZE = 1000;
    private static final ZoneId KST = ZoneId.of("Asia/Seoul");
    private static final LocalDate STARFORCE_START = LocalDate.of(2023, 12, 27);
    private static final LocalDate POTENTIAL_START = LocalDate.of(2024, 1, 25);

    private final int callsPerSecond;

    public NexonHistoryDataSource(NexonApiProperties properties) {
        // 이용자 키는 대부분 개발 단계라 초당 5회로 고정한다
        this.callsPerSecond = Math.min(properties.callsPerSecond(), 5);
    }

    @Override
    public Session open(String userApiKey) {
        return new NexonSession(new MapleStoryApi(userApiKey), new SimpleRateLimiter(callsPerSecond));
    }

    private record NexonSession(MapleStoryApi api, SimpleRateLimiter limiter) implements Session {

        @Override
        public List<StarforceEvent> starforce(LocalDate date) {
            if (date.isBefore(STARFORCE_START)) {
                return List.of();
            }
            List<StarforceEvent> events = new ArrayList<>();
            StarforceHistoryResponseDTO page = callOrNull(() -> api.getStarforceHistory(PAGE_SIZE, date.atStartOfDay()));
            while (page != null) {
                if (page.getStarforceHistory() != null) {
                    for (StarforceHistoryDTO h : page.getStarforceHistory()) {
                        events.add(new StarforceEvent(toKst(h.getDateCreate()), h.getCharacterName(), h.getTargetItem(),
                                h.getItemUpgradeResult(), h.getBeforeStarforceCount(), h.getAfterStarforceCount()));
                    }
                }
                String cursor = page.getNextCursor();
                page = cursor == null || cursor.isBlank()
                        ? null
                        : callOrNull(() -> api.getStarforceHistory(PAGE_SIZE, cursor));
            }
            return events;
        }

        @Override
        public List<PotentialEvent> potential(LocalDate date) {
            if (date.isBefore(POTENTIAL_START)) {
                return List.of();
            }
            List<PotentialEvent> events = new ArrayList<>();
            PotentialHistoryResponseDTO page = callOrNull(() -> api.getPotentialHistory(PAGE_SIZE, date.atStartOfDay()));
            while (page != null) {
                if (page.getPotentialHistory() != null) {
                    for (PotentialHistoryDTO h : page.getPotentialHistory()) {
                        String gradeAfter = h.getPotentialType() != null && h.getPotentialType().contains("에디셔널")
                                ? h.getAdditionalPotentialOptionGrade()
                                : h.getPotentialOptionGrade();
                        events.add(new PotentialEvent(toKst(h.getDateCreate()), h.getCharacterName(), h.getTargetItem(),
                                h.getPotentialType(), h.isItemUpgrade(), gradeAfter));
                    }
                }
                String cursor = page.getNextCursor();
                page = cursor == null || cursor.isBlank()
                        ? null
                        : callOrNull(() -> api.getPotentialHistory(PAGE_SIZE, cursor));
            }
            return events;
        }

        private <T> T callOrNull(Supplier<CompletableFuture<T>> request) {
            limiter.acquire();
            try {
                return request.get().join();
            } catch (CompletionException e) {
                if (e.getCause() instanceof MapleStoryApiException apiException) {
                    MapleStoryApiErrorCode code = apiException.getErrorCode();
                    if (code == MapleStoryApiErrorCode.OPENAPI00004 || code == MapleStoryApiErrorCode.OPENAPI00009) {
                        return null;
                    }
                    throw apiException;
                }
                throw e;
            }
        }

        private static LocalDateTime toKst(ZonedDateTime dateTime) {
            return dateTime == null ? null : dateTime.withZoneSameInstant(KST).toLocalDateTime();
        }
    }
}

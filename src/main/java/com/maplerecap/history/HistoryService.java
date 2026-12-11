package com.maplerecap.history;

import com.maplerecap.domain.PotentialEvent;
import com.maplerecap.domain.StarforceEvent;
import com.maplerecap.recap.RecapDates;
import com.maplerecap.recap.RecapService;
import dev.spiralmoon.maplestory.api.common.MapleStoryApiErrorCode;
import dev.spiralmoon.maplestory.api.common.MapleStoryApiException;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * 이용자 키로 1년치 강화 기록을 하루씩 모은다. 키는 이 요청 안에서만 쓰고 저장하지 않는다.
 * 하루에 스타포스와 잠재 재설정을 각각 1회 이상 부르므로 1년이면 730회 이상이 든다.
 */
@Service
public class HistoryService {

    private final HistoryDataSource source;
    private final HistoryAggregator aggregator;
    private final Clock clock;

    public HistoryService(HistoryDataSource source, HistoryAggregator aggregator, Clock clock) {
        this.source = source;
        this.aggregator = aggregator;
        this.clock = clock;
    }

    public HistoryRecap getHistory(String userApiKey, int year) {
        if (userApiKey == null || userApiKey.isBlank()) {
            throw new IllegalArgumentException("본인 넥슨 API 키가 필요합니다.");
        }
        LocalDateTime now = LocalDateTime.now(clock);
        if (year < RecapService.FIRST_YEAR || year > now.getYear()) {
            throw new IllegalArgumentException("year는 " + RecapService.FIRST_YEAR + "부터 " + now.getYear() + " 사이여야 합니다.");
        }
        LocalDate from = LocalDate.of(year, 1, 1);
        LocalDate latest = RecapDates.latestAvailable(now);
        LocalDate to = LocalDate.of(year, 12, 31).isAfter(latest) ? latest : LocalDate.of(year, 12, 31);

        HistoryDataSource.Session session = source.open(userApiKey.trim());
        List<StarforceEvent> starforce = new ArrayList<>();
        List<PotentialEvent> potential = new ArrayList<>();
        try {
            for (LocalDate date = from; !date.isAfter(to); date = date.plusDays(1)) {
                starforce.addAll(session.starforce(date));
                potential.addAll(session.potential(date));
            }
        } catch (MapleStoryApiException e) {
            if (e.getErrorCode() == MapleStoryApiErrorCode.OPENAPI00005) {
                throw new IllegalArgumentException("입력한 넥슨 API 키가 올바르지 않습니다.");
            }
            throw e;
        }
        return aggregator.aggregate(year, from, to, starforce, potential);
    }
}

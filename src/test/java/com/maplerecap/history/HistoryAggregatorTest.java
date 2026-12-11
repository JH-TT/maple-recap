package com.maplerecap.history;

import com.maplerecap.domain.PotentialEvent;
import com.maplerecap.domain.StarforceEvent;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class HistoryAggregatorTest {

    private static LocalDateTime at(int month, int day) {
        return LocalDateTime.of(2026, month, day, 12, 0);
    }

    @Test
    void 스타포스_성공_실패_파괴와_최고_단계를_센다() {
        List<StarforceEvent> events = List.of(
                new StarforceEvent(at(3, 1), "캐릭", "아케인셰이드 투핸드소드", "성공", 21, 22),
                new StarforceEvent(at(3, 1), "캐릭", "아케인셰이드 투핸드소드", "실패(유지)", 22, 22),
                new StarforceEvent(at(3, 1), "캐릭", "아케인셰이드 투핸드소드", "파괴", 22, 12),
                new StarforceEvent(at(5, 2), "캐릭", "블랙 하트", "성공", 21, 23)
        );

        HistoryRecap.StarforceRecap recap = HistoryAggregator.starforceRecap(events);

        assertThat(recap.attempts()).isEqualTo(4);
        assertThat(recap.success()).isEqualTo(2);
        assertThat(recap.fail()).isEqualTo(1);
        assertThat(recap.destroyed()).isEqualTo(1);
        assertThat(recap.highestStarReached()).isEqualTo(23);
        assertThat(recap.highestStarItem()).isEqualTo("블랙 하트");
        assertThat(recap.mostTriedItem()).isEqualTo("아케인셰이드 투핸드소드");
        assertThat(recap.mostTriedItemAttempts()).isEqualTo(3);
    }

    @Test
    void 잠재_재설정과_레전드리_달성_장비를_모은다() {
        List<PotentialEvent> events = List.of(
                new PotentialEvent(at(1, 1), "캐릭", "반지", "잠재능력", false, "유니크"),
                new PotentialEvent(at(1, 1), "캐릭", "반지", "잠재능력", true, "레전드리"),
                new PotentialEvent(at(1, 2), "캐릭", "벨트", "에디셔널 잠재능력", true, "유니크")
        );

        HistoryRecap.PotentialRecap recap = HistoryAggregator.potentialRecap(events);

        assertThat(recap.rerolls()).isEqualTo(3);
        assertThat(recap.gradeUps()).isEqualTo(2);
        assertThat(recap.rerollsByType()).isEqualTo(Map.of("잠재능력", 2, "에디셔널 잠재능력", 1));
        assertThat(recap.legendaryReached()).containsExactly("반지");
    }

    @Test
    void 가장_바빴던_날은_두_기록을_합쳐_고른다() {
        List<StarforceEvent> starforce = List.of(
                new StarforceEvent(at(3, 1), "캐릭", "A", "성공", 1, 2),
                new StarforceEvent(at(3, 2), "캐릭", "A", "성공", 2, 3));
        List<PotentialEvent> potential = List.of(
                new PotentialEvent(at(3, 2), "캐릭", "B", "잠재능력", false, "에픽"));

        assertThat(HistoryAggregator.busiestDay(starforce, potential))
                .isEqualTo(new HistoryRecap.BusiestDay(LocalDate.of(2026, 3, 2), 1, 1));
        assertThat(HistoryAggregator.busiestDay(List.of(), List.of())).isNull();
    }
}

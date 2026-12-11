package com.maplerecap.recap;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class RecapDatesTest {

    @Test
    void 지난해는_기준점과_월말_12개() {
        List<LocalDate> dates = RecapDates.snapshotDates(2025, LocalDate.of(2026, 12, 10));

        assertThat(dates).hasSize(13);
        assertThat(dates.getFirst()).isEqualTo(LocalDate.of(2024, 12, 31));
        assertThat(dates.get(2)).isEqualTo(LocalDate.of(2025, 2, 28));
        assertThat(dates.getLast()).isEqualTo(LocalDate.of(2025, 12, 31));
    }

    @Test
    void 올해는_조회_가능한_최신_날짜에서_끊는다() {
        List<LocalDate> dates = RecapDates.snapshotDates(2026, LocalDate.of(2026, 12, 10));

        assertThat(dates).hasSize(13);
        assertThat(dates.get(11)).isEqualTo(LocalDate.of(2026, 11, 30));
        assertThat(dates.getLast()).isEqualTo(LocalDate.of(2026, 12, 10));
    }

    @Test
    void 월초에는_이번_달을_빼지_않고_최신_날짜를_쓴다() {
        List<LocalDate> dates = RecapDates.snapshotDates(2026, LocalDate.of(2026, 3, 1));

        assertThat(dates).containsExactly(
                LocalDate.of(2025, 12, 31), LocalDate.of(2026, 1, 31),
                LocalDate.of(2026, 2, 28), LocalDate.of(2026, 3, 1));
    }

    @Test
    void 새해_첫날에는_기준점만_있다() {
        assertThat(RecapDates.snapshotDates(2027, LocalDate.of(2026, 12, 31)))
                .containsExactly(LocalDate.of(2026, 12, 31));
    }

    @Test
    void 오전_3시_전에는_이틀_전이_최신() {
        assertThat(RecapDates.latestAvailable(LocalDateTime.of(2026, 12, 12, 2, 30)))
                .isEqualTo(LocalDate.of(2026, 12, 10));
        assertThat(RecapDates.latestAvailable(LocalDateTime.of(2026, 12, 12, 9, 0)))
                .isEqualTo(LocalDate.of(2026, 12, 11));
    }
}

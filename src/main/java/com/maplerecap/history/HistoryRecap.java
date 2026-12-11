package com.maplerecap.history;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/** 장면 11~13: 본인 API 키로만 볼 수 있는 1년 강화 기록. */
public record HistoryRecap(
        int year,
        LocalDate dataFrom,
        LocalDate dataTo,
        StarforceRecap starforce,
        PotentialRecap potential,
        BusiestDay busiestDay
) {

    /** 장면 11 */
    public record StarforceRecap(
            int attempts,
            int success,
            int fail,
            int destroyed,
            Integer highestStarReached,
            String highestStarItem,
            String mostTriedItem,
            int mostTriedItemAttempts
    ) {
    }

    /** 장면 12 */
    public record PotentialRecap(
            int rerolls,
            int gradeUps,
            Map<String, Integer> rerollsByType,
            List<String> legendaryReached
    ) {
    }

    /** 장면 13: 스타포스와 잠재 재설정을 합쳐 가장 많이 강화한 날 */
    public record BusiestDay(LocalDate date, int starforceAttempts, int potentialRerolls) {
    }
}

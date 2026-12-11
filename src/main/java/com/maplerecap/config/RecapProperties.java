package com.maplerecap.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

/**
 * @param pastYearTtl    지난 해 리캡 캐시 유지 기간. 넥슨 정책상 수집 데이터는 30일 안에 갱신해야 한다.
 * @param currentYearTtl 올해 리캡 캐시 유지 기간. 데이터가 매일 바뀌므로 짧게 둔다.
 * @param maxChampions   함께 수집할 유니온 챔피언 부캐 최대 수.
 */
@ConfigurationProperties(prefix = "recap")
public record RecapProperties(Duration pastYearTtl, Duration currentYearTtl, int maxChampions) {

    public RecapProperties {
        if (pastYearTtl == null) {
            pastYearTtl = Duration.ofDays(30);
        }
        if (currentYearTtl == null) {
            currentYearTtl = Duration.ofHours(12);
        }
        if (maxChampions <= 0) {
            maxChampions = 6;
        }
    }
}

package com.maplerecap.domain;

import java.time.LocalDate;

/** 그 날짜의 순위. 랭킹에 없으면 null. */
public record RankingSnapshot(LocalDate date, Integer overallRank, Integer unionRank) {
}

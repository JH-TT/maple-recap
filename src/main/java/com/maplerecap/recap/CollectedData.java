package com.maplerecap.recap;

import com.maplerecap.domain.ChampionInfo;
import com.maplerecap.domain.RankingSnapshot;
import com.maplerecap.domain.UnionSnapshot;

import java.util.List;

/** 리캡 계산에 필요한 원본 데이터 묶음. */
public record CollectedData(
        int year,
        CharacterTimeline main,
        List<ChampionInfo> champions,
        List<CharacterTimeline> championTimelines,
        UnionSnapshot unionStart,
        UnionSnapshot unionEnd,
        RankingSnapshot rankingStart,
        RankingSnapshot rankingEnd
) {
}

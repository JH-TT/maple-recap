package com.maplerecap.recap;

import com.maplerecap.domain.EquipItem;
import com.maplerecap.domain.SymbolInfo;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

/**
 * 프론트엔드(3D 리캡)에 내려주는 연간 리캡.
 * 각 필드는 리캡 장면 하나에 대응한다. 장면 번호는 기획 문서의 지표 표를 따른다.
 */
public record Recap(
        String nickname,
        int year,
        LocalDate dataFrom,
        LocalDate dataTo,
        Instant generatedAt,
        CharacterRecap main,
        UnionRecap union,
        RankingRecap ranking,
        List<CharacterRecap> champions
) {

    /** 장면 1~6, 9: 캐릭터 하나의 1년 */
    public record CharacterRecap(
            String name,
            String world,
            String job,
            String imageUrl,
            String championGrade,
            Stats start,
            Stats end,
            List<MonthPoint> monthly,
            int levelGain,
            BestMonth bestMonth,
            long combatPowerGain,
            Double combatPowerGainRate,
            int equipmentChanged,
            int starforceGain,
            int arcaneSymbolGain,
            int authenticSymbolGain,
            int hexaCoreGain,
            int dojangBestFloor,
            Integer dojangBestFloorMonth,
            List<EquipItem> newItems,
            List<EquipItem> equipment,
            List<SymbolInfo> symbols
    ) {
    }

    public record Stats(
            LocalDate date,
            int level,
            double expRate,
            long combatPower,
            int starforceTotal,
            int arcaneSymbolLevelTotal,
            int authenticSymbolLevelTotal,
            int hexaCoreLevelTotal,
            int dojangBestFloor
    ) {
    }

    /** 장면 2: 성장 곡선의 점 하나 (월말 기준). imageUrl은 그 달 말의 캐릭터 모습. */
    public record MonthPoint(int month, LocalDate date, int level, double expRate, long combatPower, String imageUrl) {
    }

    /** 장면 3: 레벨 진행도가 가장 많이 오른 달 */
    public record BestMonth(int month, double levelProgressGain) {
    }

    /** 장면 7 */
    public record UnionRecap(
            Integer startLevel,
            int endLevel,
            String startGrade,
            String endGrade,
            Integer startArtifactLevel,
            int endArtifactLevel
    ) {
    }

    /** 장면 10: 연초와 연말 순위. 랭킹 밖이면 null. 순위 숫자가 작아질수록 오른 것이다. */
    public record RankingRecap(
            Integer startOverallRank,
            Integer endOverallRank,
            Integer startUnionRank,
            Integer endUnionRank
    ) {
    }
}

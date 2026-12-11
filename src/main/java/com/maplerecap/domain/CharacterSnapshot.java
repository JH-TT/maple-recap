package com.maplerecap.domain;

import java.time.LocalDate;
import java.util.List;

/**
 * 특정 날짜(KST)의 캐릭터 상태. 넥슨 API 응답에서 리캡에 필요한 값만 추린 것.
 */
public record CharacterSnapshot(
        LocalDate date,
        String name,
        String world,
        String job,
        String imageUrl,
        int level,
        double expRate,
        long combatPower,
        int starforceTotal,
        List<String> equipmentNames,
        int arcaneSymbolLevelTotal,
        int authenticSymbolLevelTotal,
        int hexaCoreLevelTotal,
        int dojangBestFloor
) {
    public CharacterSnapshot {
        equipmentNames = equipmentNames == null ? List.of() : List.copyOf(equipmentNames);
    }

    /** 레벨과 경험치 비율을 합친 진행도. 예: 285레벨 40% = 285.40 */
    public double levelProgress() {
        return level + expRate / 100.0;
    }
}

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
        List<EquipItem> equipment,
        List<SymbolInfo> symbols,
        int hexaCoreLevelTotal,
        int dojangBestFloor
) {
    public CharacterSnapshot {
        equipment = equipment == null ? List.of() : List.copyOf(equipment);
        symbols = symbols == null ? List.of() : List.copyOf(symbols);
    }

    /** 레벨과 경험치 비율을 합친 진행도. 예: 285레벨 40% = 285.40 */
    public double levelProgress() {
        return level + expRate / 100.0;
    }

    public int starforceTotal() {
        return equipment.stream().mapToInt(EquipItem::starforce).sum();
    }

    public List<String> equipmentNames() {
        return equipment.stream().map(EquipItem::name).toList();
    }

    public int arcaneSymbolLevelTotal() {
        return symbols.stream().filter(SymbolInfo::isArcane).mapToInt(SymbolInfo::level).sum();
    }

    public int authenticSymbolLevelTotal() {
        return symbols.stream().filter(SymbolInfo::isAuthentic).mapToInt(SymbolInfo::level).sum();
    }
}

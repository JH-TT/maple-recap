package com.maplerecap.recap;

import com.maplerecap.domain.CharacterSnapshot;
import com.maplerecap.domain.EquipItem;
import com.maplerecap.domain.SymbolInfo;

import java.time.LocalDate;
import java.util.List;

final class Fixtures {

    private Fixtures() {
    }

    static CharacterSnapshot snapshot(LocalDate date, int level, double expRate, long combatPower,
                                      int starforce, List<String> equipment, int dojang) {
        // 스타포스는 첫 장비에 몰아 둔다
        List<EquipItem> items = new java.util.ArrayList<>();
        for (int i = 0; i < equipment.size(); i++) {
            items.add(new EquipItem("slot" + i, equipment.get(i), "https://icon/" + equipment.get(i),
                    i == 0 ? starforce : 0, "레전드리"));
        }
        return new CharacterSnapshot(date, "테스트캐릭", "스카니아", "나이트로드", "https://img/" + date,
                level, expRate, combatPower, items,
                List.of(new SymbolInfo("아케인심볼 : 소멸의 여로", null, 20), new SymbolInfo("어센틱심볼 : 세르니움", null, 11)),
                40 + level - 270, dojang);
    }
}

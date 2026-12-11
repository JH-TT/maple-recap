package com.maplerecap.recap;

import com.maplerecap.domain.CharacterSnapshot;

import java.time.LocalDate;
import java.util.List;

final class Fixtures {

    private Fixtures() {
    }

    static CharacterSnapshot snapshot(LocalDate date, int level, double expRate, long combatPower,
                                      int starforce, List<String> equipment, int dojang) {
        return new CharacterSnapshot(date, "테스트캐릭", "스카니아", "나이트로드", "https://img/x.png",
                level, expRate, combatPower, starforce, equipment, 120, 33, 40 + level - 270, dojang);
    }
}

package com.maplerecap.recap;

import com.maplerecap.domain.CharacterSnapshot;

import java.util.Comparator;
import java.util.List;

/** 한 캐릭터의 날짜순 스냅샷 목록. 캐릭터가 없던 날짜는 빠져 있다. */
public record CharacterTimeline(String nickname, List<CharacterSnapshot> snapshots) {

    public CharacterTimeline {
        snapshots = snapshots.stream()
                .sorted(Comparator.comparing(CharacterSnapshot::date))
                .toList();
    }

    public boolean isEmpty() {
        return snapshots.isEmpty();
    }
}

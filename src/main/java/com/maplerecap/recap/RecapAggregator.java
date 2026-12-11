package com.maplerecap.recap;

import com.maplerecap.domain.ChampionInfo;
import com.maplerecap.domain.CharacterSnapshot;
import com.maplerecap.domain.EquipItem;
import com.maplerecap.domain.RankingSnapshot;
import com.maplerecap.domain.UnionSnapshot;
import com.maplerecap.recap.Recap.BestMonth;
import com.maplerecap.recap.Recap.CharacterRecap;
import com.maplerecap.recap.Recap.MonthPoint;
import com.maplerecap.recap.Recap.RankingRecap;
import com.maplerecap.recap.Recap.Stats;
import com.maplerecap.recap.Recap.UnionRecap;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/** 수집한 스냅샷으로 리캡 지표를 계산한다. API를 부르지 않는 순수 계산이라 단위 테스트가 쉽다. */
@Component
public class RecapAggregator {

    /** 장비 장면에 띄울 새 장비 아이콘 최대 수 */
    static final int MAX_NEW_ITEMS = 12;

    public Recap aggregate(String nickname, CollectedData data, Instant generatedAt) {
        if (data.main().isEmpty()) {
            throw new IllegalStateException(nickname + "의 " + data.year() + "년 데이터가 없습니다.");
        }
        Map<String, String> gradeByName = data.champions().stream()
                .collect(Collectors.toMap(ChampionInfo::name, c -> c.grade() == null ? "" : c.grade(), (a, b) -> a));

        CharacterRecap main = characterRecap(data.main(), data.year(), gradeByName.get(nickname));
        List<CharacterRecap> champions = data.championTimelines().stream()
                .filter(t -> !t.isEmpty())
                .map(t -> characterRecap(t, data.year(), gradeByName.get(t.nickname())))
                .toList();

        List<CharacterSnapshot> snapshots = data.main().snapshots();
        return new Recap(
                nickname,
                data.year(),
                snapshots.getFirst().date(),
                snapshots.getLast().date(),
                generatedAt,
                main,
                unionRecap(data.unionStart(), data.unionEnd()),
                rankingRecap(data.rankingStart(), data.rankingEnd()),
                champions
        );
    }

    CharacterRecap characterRecap(CharacterTimeline timeline, int year, String championGrade) {
        List<CharacterSnapshot> snapshots = timeline.snapshots();
        CharacterSnapshot first = snapshots.getFirst();
        CharacterSnapshot last = snapshots.getLast();

        List<MonthPoint> monthly = snapshots.stream()
                .filter(s -> s.date().getYear() == year)
                .map(s -> new MonthPoint(s.date().getMonthValue(), s.date(), s.level(), s.expRate(), s.combatPower(), s.imageUrl(), null))
                .toList();

        List<EquipItem> newItems = newItems(first.equipment(), last.equipment());
        return new CharacterRecap(
                last.name(),
                last.world(),
                last.job(),
                last.imageUrl(),
                championGrade,
                stats(first),
                stats(last),
                monthly,
                last.level() - first.level(),
                bestMonth(snapshots, year),
                last.combatPower() - first.combatPower(),
                first.combatPower() > 0
                        ? round1((last.combatPower() - first.combatPower()) * 100.0 / first.combatPower())
                        : null,
                newItems.size(),
                last.starforceTotal() - first.starforceTotal(),
                last.arcaneSymbolLevelTotal() - first.arcaneSymbolLevelTotal(),
                last.authenticSymbolLevelTotal() - first.authenticSymbolLevelTotal(),
                last.hexaCoreLevelTotal() - first.hexaCoreLevelTotal(),
                last.dojangBestFloor(),
                dojangBestFloorMonth(snapshots, last.dojangBestFloor(), year),
                newItems.stream()
                        .sorted(Comparator.comparingInt(EquipItem::starforce).reversed())
                        .limit(MAX_NEW_ITEMS)
                        .toList(),
                last.equipment(),
                last.symbols()
        );
    }

    /** 연속한 두 스냅샷 사이 레벨 진행도 증가가 가장 큰 달. 비교할 스냅샷이 하나뿐이면 null. */
    static BestMonth bestMonth(List<CharacterSnapshot> snapshots, int year) {
        BestMonth best = null;
        for (int i = 1; i < snapshots.size(); i++) {
            CharacterSnapshot prev = snapshots.get(i - 1);
            CharacterSnapshot cur = snapshots.get(i);
            if (cur.date().getYear() != year) {
                continue;
            }
            double gain = round2(cur.levelProgress() - prev.levelProgress());
            if (best == null || gain > best.levelProgressGain()) {
                best = new BestMonth(cur.date().getMonthValue(), gain);
            }
        }
        return best;
    }

    /** 연초에 없던 장비 이름이 연말에 생긴 장비들. 같은 이름 장비가 여러 개일 수 있어 개수로 비교한다. */
    static List<EquipItem> newItems(List<EquipItem> before, List<EquipItem> after) {
        Map<String, Long> remaining = before.stream()
                .collect(Collectors.groupingBy(EquipItem::name, Collectors.counting()));
        List<EquipItem> added = new ArrayList<>();
        for (EquipItem item : after) {
            Long count = remaining.get(item.name());
            if (count == null || count == 0) {
                added.add(item);
            } else {
                remaining.put(item.name(), count - 1);
            }
        }
        return added;
    }

    /** 최고 층수를 처음 기록한 스냅샷의 달. 연초부터 이미 그 층이었으면 null. */
    static Integer dojangBestFloorMonth(List<CharacterSnapshot> snapshots, int bestFloor, int year) {
        if (bestFloor <= 0) {
            return null;
        }
        for (CharacterSnapshot s : snapshots) {
            if (s.dojangBestFloor() >= bestFloor) {
                return s.date().getYear() == year && s != snapshots.getFirst() ? s.date().getMonthValue() : null;
            }
        }
        return null;
    }

    private static UnionRecap unionRecap(UnionSnapshot start, UnionSnapshot end) {
        if (end == null) {
            return null;
        }
        return new UnionRecap(
                start == null ? null : start.level(),
                end.level(),
                start == null ? null : start.grade(),
                end.grade(),
                start == null ? null : start.artifactLevel(),
                end.artifactLevel()
        );
    }

    private static RankingRecap rankingRecap(RankingSnapshot start, RankingSnapshot end) {
        if (start == null && end == null) {
            return null;
        }
        return new RankingRecap(
                start == null ? null : start.overallRank(),
                end == null ? null : end.overallRank(),
                start == null ? null : start.unionRank(),
                end == null ? null : end.unionRank()
        );
    }

    private static Stats stats(CharacterSnapshot s) {
        return new Stats(s.date(), s.level(), s.expRate(), s.combatPower(), s.starforceTotal(),
                s.arcaneSymbolLevelTotal(), s.authenticSymbolLevelTotal(), s.hexaCoreLevelTotal(), s.dojangBestFloor());
    }

    private static double round1(double v) {
        return Math.round(v * 10.0) / 10.0;
    }

    private static double round2(double v) {
        return Math.round(v * 100.0) / 100.0;
    }
}

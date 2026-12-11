package com.maplerecap.recap;

import com.maplerecap.domain.ChampionInfo;
import com.maplerecap.domain.CharacterSnapshot;
import com.maplerecap.domain.EquipItem;
import com.maplerecap.domain.RankingSnapshot;
import com.maplerecap.domain.UnionSnapshot;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

import static com.maplerecap.recap.Fixtures.snapshot;
import static org.assertj.core.api.Assertions.assertThat;

class RecapAggregatorTest {

    private final RecapAggregator aggregator = new RecapAggregator();

    @Test
    void 연초_대비_성장과_가장_많이_성장한_달을_계산한다() {
        List<CharacterSnapshot> snapshots = List.of(
                snapshot(LocalDate.of(2025, 12, 31), 280, 10.0, 100_000_000L, 200, List.of("A", "B", "B"), 60),
                snapshot(LocalDate.of(2026, 1, 31), 281, 50.0, 120_000_000L, 210, List.of("A", "B", "B"), 60),
                snapshot(LocalDate.of(2026, 2, 28), 284, 20.0, 150_000_000L, 230, List.of("A", "B", "C"), 65),
                snapshot(LocalDate.of(2026, 3, 31), 285, 0.0, 150_000_000L, 230, List.of("D", "B", "C"), 65)
        );
        CollectedData data = new CollectedData(2026, new CharacterTimeline("테스트캐릭", snapshots),
                List.of(), List.of(),
                new UnionSnapshot(LocalDate.of(2025, 12, 31), 8000, "그랜드 마스터 유니온 1", 40),
                new UnionSnapshot(LocalDate.of(2026, 3, 31), 8500, "그랜드 마스터 유니온 3", 45),
                new RankingSnapshot(LocalDate.of(2025, 12, 31), 5000, 300),
                new RankingSnapshot(LocalDate.of(2026, 3, 31), 3200, null));

        Recap recap = aggregator.aggregate("테스트캐릭", data, Instant.EPOCH);
        Recap.CharacterRecap main = recap.main();

        assertThat(recap.dataFrom()).isEqualTo(LocalDate.of(2025, 12, 31));
        assertThat(recap.dataTo()).isEqualTo(LocalDate.of(2026, 3, 31));
        assertThat(main.levelGain()).isEqualTo(5);
        // 1월 +1.40, 2월 +2.70, 3월 +0.80
        assertThat(main.bestMonth()).isEqualTo(new Recap.BestMonth(2, 2.7));
        assertThat(main.combatPowerGain()).isEqualTo(50_000_000L);
        assertThat(main.combatPowerGainRate()).isEqualTo(50.0);
        assertThat(main.starforceGain()).isEqualTo(30);
        assertThat(main.equipmentChanged()).isEqualTo(2);
        assertThat(main.newItems()).extracting(EquipItem::name).containsExactly("D", "C");
        assertThat(main.newItems().getFirst().icon()).isEqualTo("https://icon/D");
        assertThat(main.equipment()).hasSize(3);
        assertThat(main.symbols()).hasSize(2);
        assertThat(main.monthly().getFirst().imageUrl()).isEqualTo("https://img/2026-01-31");
        assertThat(main.dojangBestFloor()).isEqualTo(65);
        assertThat(main.dojangBestFloorMonth()).isEqualTo(2);
        assertThat(main.monthly()).extracting(Recap.MonthPoint::month).containsExactly(1, 2, 3);
        assertThat(recap.union().startLevel()).isEqualTo(8000);
        assertThat(recap.union().endLevel()).isEqualTo(8500);
        assertThat(recap.ranking()).isEqualTo(new Recap.RankingRecap(5000, 3200, 300, null));
    }

    @Test
    void 올해_만든_부캐는_첫_스냅샷부터_계산하고_챔피언_등급을_붙인다() {
        CharacterSnapshot main = snapshot(LocalDate.of(2026, 1, 31), 280, 0, 1L, 0, List.of(), 0);
        List<CharacterSnapshot> sub = List.of(
                snapshot(LocalDate.of(2026, 6, 30), 200, 0, 1_000_000L, 0, List.of(), 0),
                snapshot(LocalDate.of(2026, 7, 31), 230, 0, 5_000_000L, 0, List.of(), 0)
        );
        CollectedData data = new CollectedData(2026, new CharacterTimeline("테스트캐릭", List.of(main)),
                List.of(new ChampionInfo("부캐", 1, "SS", "비숍")),
                List.of(new CharacterTimeline("부캐", sub), new CharacterTimeline("사라진부캐", List.of())),
                null, null, null, null);

        Recap recap = aggregator.aggregate("테스트캐릭", data, Instant.EPOCH);

        assertThat(recap.main().bestMonth()).isNull();
        assertThat(recap.union()).isNull();
        assertThat(recap.ranking()).isNull();
        assertThat(recap.champions()).hasSize(1);
        Recap.CharacterRecap champion = recap.champions().getFirst();
        assertThat(champion.championGrade()).isEqualTo("SS");
        assertThat(champion.levelGain()).isEqualTo(30);
        assertThat(champion.bestMonth()).isEqualTo(new Recap.BestMonth(7, 30.0));
        assertThat(champion.dojangBestFloorMonth()).isNull();
    }

    @Test
    void 같은_이름_장비는_개수로_비교한다() {
        EquipItem ring = new EquipItem("반지1", "반지", null, 0, null);
        assertThat(RecapAggregator.newItems(List.of(ring, ring), List.of(ring, ring, ring))).hasSize(1);
        assertThat(RecapAggregator.newItems(List.of(ring), List.of(ring))).isEmpty();
    }
}

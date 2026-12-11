package com.maplerecap.recap;

import com.maplerecap.config.RecapProperties;
import com.maplerecap.domain.ChampionInfo;
import com.maplerecap.domain.CharacterSnapshot;
import com.maplerecap.domain.RankingSnapshot;
import com.maplerecap.domain.UnionSnapshot;
import com.maplerecap.source.CharacterNotFoundException;
import com.maplerecap.source.MapleDataSource;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static com.maplerecap.recap.Fixtures.snapshot;
import static org.assertj.core.api.Assertions.assertThat;

class RecapCollectorTest {

    private static final LocalDate D0 = LocalDate.of(2025, 12, 31);
    private static final LocalDate D1 = LocalDate.of(2026, 1, 31);

    @Test
    void 본캐와_챔피언_부캐를_모으고_본캐_중복과_못_찾은_부캐는_뺀다() {
        MapleDataSource source = new MapleDataSource() {
            final Map<String, String> ocids = Map.of("본캐", "o-main", "부캐1", "o-sub1");

            @Override
            public String findOcid(String nickname) {
                String ocid = ocids.get(nickname);
                if (ocid == null) {
                    throw new CharacterNotFoundException(nickname);
                }
                return ocid;
            }

            @Override
            public Optional<CharacterSnapshot> characterSnapshot(String ocid, LocalDate date) {
                if (ocid.equals("o-sub1") && date.equals(D0)) {
                    return Optional.empty(); // 연초에는 없던 캐릭터
                }
                return Optional.of(snapshot(date, 250, 0, 1L, 0, List.of(), 0));
            }

            @Override
            public Optional<UnionSnapshot> union(String ocid, LocalDate date) {
                return Optional.of(new UnionSnapshot(date, 8000, "G", 40));
            }

            @Override
            public RankingSnapshot ranking(String ocid, String characterName, String worldName, LocalDate date) {
                return new RankingSnapshot(date, ocid.equals("o-main") ? 100 : null, null);
            }

            @Override
            public List<ChampionInfo> unionChampions(String ocid, LocalDate date) {
                return List.of(
                        new ChampionInfo("본캐", 1, "SSS", "나이트로드"),
                        new ChampionInfo("부캐1", 2, "S", "비숍"),
                        new ChampionInfo("닉변한부캐", 3, "A", "히어로"));
            }
        };
        RecapCollector collector = new RecapCollector(source, new RecapProperties(null, null, 6, null, null));

        CollectedData data = collector.collect("본캐", 2026, List.of(D0, D1));

        assertThat(data.main().snapshots()).hasSize(2);
        assertThat(data.champions()).extracting(ChampionInfo::name).containsExactly("부캐1", "닉변한부캐");
        assertThat(data.championTimelines()).hasSize(1);
        assertThat(data.championTimelines().getFirst().snapshots()).hasSize(1);
        assertThat(data.unionStart().date()).isEqualTo(D0);
        assertThat(data.unionEnd().date()).isEqualTo(D1);
        assertThat(data.rankingStart().date()).isEqualTo(D0);
        assertThat(data.rankingEnd().overallRank()).isEqualTo(100);
    }
}

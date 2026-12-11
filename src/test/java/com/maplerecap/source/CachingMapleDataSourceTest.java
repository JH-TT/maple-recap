package com.maplerecap.source;

import com.maplerecap.config.RecapProperties;
import com.maplerecap.domain.ChampionInfo;
import com.maplerecap.domain.CharacterSnapshot;
import com.maplerecap.domain.EquipItem;
import com.maplerecap.domain.RankingSnapshot;
import com.maplerecap.domain.SymbolInfo;
import com.maplerecap.domain.UnionSnapshot;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class CachingMapleDataSourceTest {

    static final ZoneId KST = ZoneId.of("Asia/Seoul");
    static final LocalDate TODAY = LocalDate.of(2026, 12, 11);
    static final LocalDate OLD = LocalDate.of(2026, 1, 31);
    static final LocalDate YESTERDAY = TODAY.minusDays(1);

    /** 호출 수를 세는 가짜 넥슨 소스. */
    static class CountingSource implements MapleDataSource {
        int calls;

        @Override
        public String findOcid(String nickname) {
            calls++;
            return "ocid-" + nickname;
        }

        @Override
        public Optional<CharacterSnapshot> characterSnapshot(String ocid, LocalDate date) {
            calls++;
            if (date.isBefore(LocalDate.of(2026, 1, 1))) {
                return Optional.empty(); // 생성 전
            }
            return Optional.of(new CharacterSnapshot(date, "희간디", "베라", "팬텀", "img", 290, 12.5, 300_000_000L,
                    List.of(new EquipItem("모자", "앱솔 모자", "icon", 22, "레전드리")),
                    List.of(new SymbolInfo("어센틱심볼 : 세르니움", "s", 11)), 200, 62));
        }

        @Override
        public Optional<UnionSnapshot> union(String ocid, LocalDate date) {
            calls++;
            return Optional.of(new UnionSnapshot(date, 9500, "그랜드 마스터 유니온 4", 59));
        }

        @Override
        public List<ChampionInfo> unionChampions(String ocid, LocalDate date) {
            calls++;
            return List.of(new ChampionInfo("싸롱스톰", 1, "S", "듀얼블레이더"));
        }

        @Override
        public RankingSnapshot ranking(String ocid, String characterName, String worldName, LocalDate date) {
            calls++;
            return new RankingSnapshot(date, 72754, null);
        }
    }

    final CountingSource nexon = new CountingSource();
    final Map<String, SourceCacheEntry> store = new HashMap<>();
    Instant now = TODAY.atTime(12, 0).atZone(KST).toInstant();

    CachingMapleDataSource cache() {
        SourceCacheRepository repository = mock(SourceCacheRepository.class);
        when(repository.findById(anyString())).thenAnswer(inv -> Optional.ofNullable(store.get(inv.<String>getArgument(0))));
        when(repository.save(any())).thenAnswer(inv -> {
            SourceCacheEntry e = inv.getArgument(0);
            store.put(e.getId(), e);
            return e;
        });
        Clock clock = Clock.fixed(now, KST);
        return new CachingMapleDataSource((MapleDataSource) nexon, repository, JsonMapper.builder().build(),
                new RecapProperties(null, null, 6, null, null), clock);
    }

    @Test
    void 두번째_조회는_넥슨을_부르지_않고_값이_같다() {
        CharacterSnapshot first = cache().characterSnapshot("o", OLD).orElseThrow();
        UnionSnapshot union = cache().union("o", OLD).orElseThrow();
        List<ChampionInfo> champions = cache().unionChampions("o", OLD);
        RankingSnapshot ranking = cache().ranking("o", "희간디", "베라", OLD);
        cache().findOcid("희간디");
        assertThat(nexon.calls).isEqualTo(5);

        assertThat(cache().characterSnapshot("o", OLD)).contains(first);
        assertThat(cache().union("o", OLD)).contains(union);
        assertThat(cache().unionChampions("o", OLD)).isEqualTo(champions);
        assertThat(cache().ranking("o", "희간디", "베라", OLD)).isEqualTo(ranking);
        assertThat(cache().findOcid("희간디")).isEqualTo("ocid-희간디");
        assertThat(nexon.calls).isEqualTo(5);
    }

    @Test
    void 데이터가_없던_날짜도_저장해서_다시_묻지_않는다() {
        LocalDate beforeCreated = LocalDate.of(2025, 12, 31);
        assertThat(cache().characterSnapshot("o", beforeCreated)).isEmpty();
        assertThat(cache().characterSnapshot("o", beforeCreated)).isEmpty();
        assertThat(nexon.calls).isEqualTo(1);
    }

    @Test
    void 지난_날짜는_며칠_지나도_재사용하고_어제_데이터는_몇시간_뒤_다시_묻는다() {
        cache().characterSnapshot("o", OLD);
        cache().characterSnapshot("o", YESTERDAY);
        assertThat(nexon.calls).isEqualTo(2);

        now = now.plus(Duration.ofHours(7));
        cache().characterSnapshot("o", OLD);
        cache().characterSnapshot("o", YESTERDAY);
        assertThat(nexon.calls).isEqualTo(3);

        now = now.plus(Duration.ofDays(31));
        cache().characterSnapshot("o", OLD);
        assertThat(nexon.calls).isEqualTo(4);
    }
}

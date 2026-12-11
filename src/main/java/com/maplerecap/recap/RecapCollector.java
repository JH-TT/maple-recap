package com.maplerecap.recap;

import com.maplerecap.config.RecapProperties;
import com.maplerecap.domain.ChampionInfo;
import com.maplerecap.domain.CharacterSnapshot;
import com.maplerecap.domain.RankingSnapshot;
import com.maplerecap.domain.UnionSnapshot;
import com.maplerecap.source.CharacterNotFoundException;
import com.maplerecap.source.MapleDataSource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * 본캐와 유니온 챔피언 부캐의 월별 스냅샷을 모은다.
 * 캐릭터 하나에 날짜당 API 6회를 쓰므로 13개 날짜면 78회 정도다.
 */
@Component
public class RecapCollector {

    private static final Logger log = LoggerFactory.getLogger(RecapCollector.class);

    private final MapleDataSource source;
    private final RecapProperties properties;

    public RecapCollector(MapleDataSource source, RecapProperties properties) {
        this.source = source;
        this.properties = properties;
    }

    public CollectedData collect(String nickname, int year, List<LocalDate> dates) {
        if (dates.isEmpty()) {
            throw new IllegalArgumentException(year + "년 데이터는 아직 조회할 수 없습니다.");
        }
        String ocid = source.findOcid(nickname);
        CharacterTimeline main = timeline(nickname, ocid, dates);

        LocalDate first = dates.getFirst();
        LocalDate last = dates.getLast();
        UnionSnapshot unionStart = source.union(ocid, first).orElse(null);
        UnionSnapshot unionEnd = source.union(ocid, last).orElse(null);
        RankingSnapshot rankingStart = null;
        RankingSnapshot rankingEnd = null;
        if (!main.isEmpty()) {
            CharacterSnapshot firstSnapshot = main.snapshots().getFirst();
            CharacterSnapshot lastSnapshot = main.snapshots().getLast();
            rankingStart = source.ranking(ocid, firstSnapshot.name(), firstSnapshot.world(), firstSnapshot.date());
            rankingEnd = source.ranking(ocid, lastSnapshot.name(), lastSnapshot.world(), lastSnapshot.date());
        }

        List<ChampionInfo> champions = source.unionChampions(ocid, last).stream()
                .filter(c -> !c.name().equals(nickname))
                .limit(properties.maxChampions())
                .toList();

        List<CharacterTimeline> championTimelines = new ArrayList<>();
        for (ChampionInfo champion : champions) {
            try {
                String championOcid = source.findOcid(champion.name());
                championTimelines.add(timeline(champion.name(), championOcid, dates));
            } catch (CharacterNotFoundException e) {
                // 닉네임 변경 등으로 찾지 못한 부캐는 건너뛴다
                log.info("champion not found: {}", champion.name());
            }
        }
        return new CollectedData(year, main, champions, championTimelines, unionStart, unionEnd, rankingStart, rankingEnd);
    }

    private CharacterTimeline timeline(String nickname, String ocid, List<LocalDate> dates) {
        List<CharacterSnapshot> snapshots = new ArrayList<>();
        for (LocalDate date : dates) {
            Optional<CharacterSnapshot> snapshot = source.characterSnapshot(ocid, date);
            snapshot.ifPresent(snapshots::add);
        }
        return new CharacterTimeline(nickname, snapshots);
    }
}

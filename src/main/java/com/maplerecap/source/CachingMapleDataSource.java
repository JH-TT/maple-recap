package com.maplerecap.source;

import com.maplerecap.config.RecapProperties;
import com.maplerecap.domain.ChampionInfo;
import com.maplerecap.domain.CharacterSnapshot;
import com.maplerecap.domain.RankingSnapshot;
import com.maplerecap.domain.UnionSnapshot;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JavaType;
import tools.jackson.databind.json.JsonMapper;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;

/**
 * 넥슨 호출 결과를 (종류, ocid, 날짜) 단위로 DB에 저장해 두고 재사용한다.
 * <ul>
 *   <li>지난 날짜(어제보다 이전): 데이터가 바뀌지 않으므로 {@code recap.source-ttl}(기본 30일, 넥슨 데이터 보관 정책) 동안 그대로 쓴다.</li>
 *   <li>어제 이후 날짜: 넥슨 쪽 갱신(랭킹 등)이 늦게 반영될 수 있어 {@code recap.recent-source-ttl}(기본 6시간)만 쓴다.</li>
 * </ul>
 * 그래서 리캡을 다시 만들거나 ?refresh=true로 새로 고쳐도, 넥슨에는 없는 날짜만 묻는다.
 */
@Primary
@Component
public class CachingMapleDataSource implements MapleDataSource {

    private static final String NONE = "null";

    private final MapleDataSource delegate;
    private final SourceCacheRepository repository;
    private final JsonMapper jsonMapper;
    private final RecapProperties properties;
    private final Clock clock;

    @Autowired
    public CachingMapleDataSource(NexonMapleDataSource delegate, SourceCacheRepository repository,
                                  JsonMapper jsonMapper, RecapProperties properties, Clock clock) {
        this((MapleDataSource) delegate, repository, jsonMapper, properties, clock);
    }

    CachingMapleDataSource(MapleDataSource delegate, SourceCacheRepository repository,
                           JsonMapper jsonMapper, RecapProperties properties, Clock clock) {
        this.delegate = delegate;
        this.repository = repository;
        this.jsonMapper = jsonMapper;
        this.properties = properties;
        this.clock = clock;
    }

    @Override
    public String findOcid(String nickname) {
        // 닉네임은 바뀔 수 있어 날짜와 상관없이 짧게 둔다. 없는 캐릭터는 저장하지 않는다(예외가 그대로 나간다).
        return cached("ocid|" + nickname, properties.recentSourceTtl(),
                jsonMapper.constructType(String.class), () -> delegate.findOcid(nickname));
    }

    @Override
    public Optional<CharacterSnapshot> characterSnapshot(String ocid, LocalDate date) {
        CharacterSnapshot value = cached(key("character", ocid, date), ttl(date),
                jsonMapper.constructType(CharacterSnapshot.class),
                () -> delegate.characterSnapshot(ocid, date).orElse(null));
        return Optional.ofNullable(value);
    }

    @Override
    public Optional<UnionSnapshot> union(String ocid, LocalDate date) {
        UnionSnapshot value = cached(key("union", ocid, date), ttl(date),
                jsonMapper.constructType(UnionSnapshot.class),
                () -> delegate.union(ocid, date).orElse(null));
        return Optional.ofNullable(value);
    }

    @Override
    public List<ChampionInfo> unionChampions(String ocid, LocalDate date) {
        JavaType type = jsonMapper.getTypeFactory().constructCollectionType(List.class, ChampionInfo.class);
        List<ChampionInfo> value = cached(key("champions", ocid, date), ttl(date), type,
                () -> delegate.unionChampions(ocid, date));
        return value == null ? List.of() : value;
    }

    @Override
    public RankingSnapshot ranking(String ocid, String characterName, String worldName, LocalDate date) {
        return cached(key("ranking", ocid, date), ttl(date),
                jsonMapper.constructType(RankingSnapshot.class),
                () -> delegate.ranking(ocid, characterName, worldName, date));
    }

    private static String key(String kind, String ocid, LocalDate date) {
        return kind + "|" + ocid + "|" + date;
    }

    private Duration ttl(LocalDate date) {
        LocalDate yesterday = LocalDate.now(clock).minusDays(1);
        return date.isBefore(yesterday) ? properties.sourceTtl() : properties.recentSourceTtl();
    }

    private <T> T cached(String key, Duration ttl, JavaType type, Supplier<T> loader) {
        Instant now = clock.instant();
        Optional<SourceCacheEntry> entry = repository.findById(key);
        if (entry.isPresent() && entry.get().getCreatedAt().plus(ttl).isAfter(now)) {
            String payload = entry.get().getPayload();
            return payload == null || NONE.equals(payload) ? null : jsonMapper.readValue(payload, type);
        }
        T value = loader.get();
        String payload = value == null ? NONE : jsonMapper.writeValueAsString(value);
        if (entry.isPresent()) {
            entry.get().update(payload, now);
            repository.save(entry.get());
        } else {
            repository.save(new SourceCacheEntry(key, payload, now));
        }
        return value;
    }
}

package com.maplerecap.source;

import com.maplerecap.config.NexonApiProperties;
import com.maplerecap.domain.ChampionInfo;
import com.maplerecap.domain.CharacterSnapshot;
import com.maplerecap.domain.EquipItem;
import com.maplerecap.domain.SymbolInfo;
import com.maplerecap.domain.RankingSnapshot;
import com.maplerecap.domain.UnionSnapshot;
import dev.spiralmoon.maplestory.api.common.MapleStoryApiErrorCode;
import dev.spiralmoon.maplestory.api.common.MapleStoryApiException;
import dev.spiralmoon.maplestory.api.kms.MapleStoryApi;
import dev.spiralmoon.maplestory.api.kms.dto.character.CharacterBasicDTO;
import dev.spiralmoon.maplestory.api.kms.dto.character.CharacterDTO;
import dev.spiralmoon.maplestory.api.kms.dto.character.CharacterDojangDTO;
import dev.spiralmoon.maplestory.api.kms.dto.character.CharacterFinalStatDTO;
import dev.spiralmoon.maplestory.api.kms.dto.character.CharacterHexaMatrixDTO;
import dev.spiralmoon.maplestory.api.kms.dto.character.CharacterHexaMatrixEquipmentDTO;
import dev.spiralmoon.maplestory.api.kms.dto.character.CharacterItemEquipmentDTO;
import dev.spiralmoon.maplestory.api.kms.dto.character.CharacterItemEquipmentInfoDTO;
import dev.spiralmoon.maplestory.api.kms.dto.character.CharacterStatDTO;
import dev.spiralmoon.maplestory.api.kms.dto.character.CharacterSymbolEquipmentDTO;
import dev.spiralmoon.maplestory.api.kms.dto.character.CharacterSymbolEquipmentInfoDTO;
import dev.spiralmoon.maplestory.api.kms.dto.ranking.OverallRankingResponseDTO;
import dev.spiralmoon.maplestory.api.kms.dto.ranking.UnionRankingResponseDTO;
import dev.spiralmoon.maplestory.api.kms.dto.union.UnionChampionDTO;
import dev.spiralmoon.maplestory.api.kms.dto.union.UnionDTO;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Supplier;

/**
 * 넥슨 Open API(maplestory-openapi 라이브러리)로 {@link MapleDataSource}를 구현한다.
 */
@Component
public class NexonMapleDataSource implements MapleDataSource {

    private static final Logger log = LoggerFactory.getLogger(NexonMapleDataSource.class);
    private static final String COMBAT_POWER = "전투력";

    private final MapleStoryApi api;
    private final SimpleRateLimiter rateLimiter;
    private final AtomicLong callCount = new AtomicLong();

    public NexonMapleDataSource(MapleStoryApi api, NexonApiProperties properties) {
        this.api = api;
        this.rateLimiter = new SimpleRateLimiter(properties.callsPerSecond());
    }

    @Override
    public String findOcid(String nickname) {
        try {
            CharacterDTO character = call(() -> api.getCharacter(nickname));
            if (character == null || character.getOcid() == null) {
                throw new CharacterNotFoundException(nickname);
            }
            return character.getOcid();
        } catch (MapleStoryApiException e) {
            if (e.getErrorCode() == MapleStoryApiErrorCode.OPENAPI00004) {
                throw new CharacterNotFoundException(nickname);
            }
            throw e;
        }
    }

    @Override
    public Optional<CharacterSnapshot> characterSnapshot(String ocid, LocalDate date) {
        LocalDateTime at = date.atStartOfDay();
        CharacterBasicDTO basic = callOrNull(() -> api.getCharacterBasic(ocid, at));
        if (basic == null || basic.getCharacterName() == null) {
            // 그 날짜에 캐릭터가 없었다 (생성 전 등)
            return Optional.empty();
        }
        CharacterStatDTO stat = callOrNull(() -> api.getCharacterStat(ocid, at));
        CharacterItemEquipmentDTO equipment = callOrNull(() -> api.getCharacterItemEquipment(ocid, at));
        CharacterSymbolEquipmentDTO symbol = callOrNull(() -> api.getCharacterSymbolEquipment(ocid, at));
        CharacterHexaMatrixDTO hexa = callOrNull(() -> api.getCharacterHexaMatrix(ocid, at));
        CharacterDojangDTO dojang = callOrNull(() -> api.getCharacterDojang(ocid, at));

        List<CharacterItemEquipmentInfoDTO> items = equipment == null || equipment.getItemEquipment() == null
                ? List.of()
                : equipment.getItemEquipment();
        List<CharacterSymbolEquipmentInfoDTO> symbols = symbol == null || symbol.getSymbol() == null
                ? List.of()
                : symbol.getSymbol();

        return Optional.of(new CharacterSnapshot(
                date,
                basic.getCharacterName(),
                basic.getWorldName(),
                basic.getCharacterClass(),
                basic.getCharacterImage(),
                (int) basic.getCharacterLevel(),
                parseDouble(basic.getCharacterExpRate()),
                combatPower(stat),
                items.stream()
                        .filter(i -> i.getItemName() != null)
                        .map(i -> new EquipItem(i.getItemEquipmentSlot(), i.getItemName(), i.getItemIcon(),
                                parseInt(i.getStarforce()), i.getPotentialOptionGrade()))
                        .toList(),
                symbols.stream()
                        .filter(sym -> sym.getSymbolName() != null)
                        .map(sym -> new SymbolInfo(sym.getSymbolName(), sym.getSymbolIcon(), (int) sym.getSymbolLevel()))
                        .toList(),
                hexaLevelSum(hexa),
                dojang == null ? 0 : dojang.getDojangBestFloor()
        ));
    }

    @Override
    public Optional<UnionSnapshot> union(String ocid, LocalDate date) {
        UnionDTO union = callOrNull(() -> api.getUnion(ocid, date.atStartOfDay()));
        if (union == null || union.getUnionLevel() == null) {
            return Optional.empty();
        }
        return Optional.of(new UnionSnapshot(
                date,
                union.getUnionLevel(),
                union.getUnionGrade(),
                union.getUnionArtifactLevel() == null ? 0 : union.getUnionArtifactLevel()
        ));
    }

    @Override
    public List<ChampionInfo> unionChampions(String ocid, LocalDate date) {
        UnionChampionDTO dto = callOrNull(() -> api.getUnionChampion(ocid, date.atStartOfDay()));
        if (dto == null || dto.getUnionChampion() == null) {
            return List.of();
        }
        return dto.getUnionChampion().stream()
                .filter(c -> c.getChampionName() != null)
                .map(c -> new ChampionInfo(c.getChampionName(), c.getChampionSlot(), c.getChampionGrade(), c.getChampionClass()))
                .toList();
    }

    @Override
    public RankingSnapshot ranking(String ocid, String characterName, String worldName, LocalDate date) {
        LocalDateTime at = date.atStartOfDay();
        OverallRankingResponseDTO overall = callOrNull(() -> api.getOverallRanking(null, null, null, ocid, null, at));
        UnionRankingResponseDTO union = worldName == null
                ? null
                : callOrNull(() -> api.getUnionRanking(worldName, ocid, null, at));
        // ocid를 넣으면 그 캐릭터가 있는 페이지가 오므로 이름으로 한 번 더 고른다
        Integer overallRank = overall == null || overall.getRanking() == null ? null
                : overall.getRanking().stream()
                        .filter(r -> characterName.equals(r.getCharacterName()))
                        .map(r -> r.getRanking()).findFirst().orElse(null);
        Integer unionRank = union == null || union.getRanking() == null ? null
                : union.getRanking().stream()
                        .filter(r -> characterName.equals(r.getCharacterName()))
                        .map(r -> r.getRanking()).findFirst().orElse(null);
        return new RankingSnapshot(date, overallRank, unionRank);
    }

    // --- 호출 도우미 ---

    /** 앱이 뜬 뒤 넥슨에 보낸 요청 수. 하루 호출 한도를 가늠할 때 쓴다. */
    public long callCount() {
        return callCount.get();
    }

    private <T> T call(Supplier<CompletableFuture<T>> request) {
        rateLimiter.acquire();
        log.debug("nexon call #{}", callCount.incrementAndGet());
        try {
            return request.get().join();
        } catch (CompletionException e) {
            if (e.getCause() instanceof MapleStoryApiException apiException) {
                throw apiException;
            }
            throw e;
        }
    }

    /** 데이터가 없거나 요청 형식 오류(해당 날짜에 캐릭터 없음 등)면 null. 키 오류, 호출 한도 초과, 점검은 그대로 던진다. */
    private <T> T callOrNull(Supplier<CompletableFuture<T>> request) {
        try {
            return call(request);
        } catch (MapleStoryApiException e) {
            MapleStoryApiErrorCode code = e.getErrorCode();
            if (code == MapleStoryApiErrorCode.OPENAPI00004 || code == MapleStoryApiErrorCode.OPENAPI00009) {
                log.debug("no data: {} {}", code, e.getMessage());
                return null;
            }
            throw e;
        }
    }

    static long combatPower(CharacterStatDTO stat) {
        if (stat == null || stat.getFinalStat() == null) {
            return 0L;
        }
        return stat.getFinalStat().stream()
                .filter(s -> COMBAT_POWER.equals(s.getStatName()))
                .map(CharacterFinalStatDTO::getStatValue)
                .findFirst()
                .map(NexonMapleDataSource::parseLong)
                .orElse(0L);
    }

    private static int hexaLevelSum(CharacterHexaMatrixDTO hexa) {
        if (hexa == null || hexa.getCharacterHexaCoreEquipment() == null) {
            return 0;
        }
        return hexa.getCharacterHexaCoreEquipment().stream()
                .map(CharacterHexaMatrixEquipmentDTO::getHexaCoreLevel)
                .filter(Objects::nonNull)
                .mapToInt(Long::intValue)
                .sum();
    }

    static int parseInt(String value) {
        return (int) parseLong(value);
    }

    static long parseLong(String value) {
        if (value == null || value.isBlank()) {
            return 0L;
        }
        try {
            return Long.parseLong(value.replace(",", "").trim());
        } catch (NumberFormatException e) {
            return 0L;
        }
    }

    static double parseDouble(String value) {
        if (value == null || value.isBlank()) {
            return 0.0;
        }
        try {
            return Double.parseDouble(value.replace("%", "").trim());
        } catch (NumberFormatException e) {
            return 0.0;
        }
    }
}

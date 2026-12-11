package com.maplerecap.source;

import com.maplerecap.domain.ChampionInfo;
import com.maplerecap.domain.CharacterSnapshot;
import com.maplerecap.domain.RankingSnapshot;
import com.maplerecap.domain.UnionSnapshot;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/**
 * 메이플 데이터 조회 포트. 리캡 로직은 이 인터페이스만 알고, 넥슨 API 세부 사항은 구현체가 숨긴다.
 */
public interface MapleDataSource {

    /** 닉네임으로 ocid를 찾는다. 없으면 {@link CharacterNotFoundException}. */
    String findOcid(String nickname);

    /** 그 날짜에 캐릭터가 없었거나 데이터가 없으면 empty. */
    Optional<CharacterSnapshot> characterSnapshot(String ocid, LocalDate date);

    Optional<UnionSnapshot> union(String ocid, LocalDate date);

    List<ChampionInfo> unionChampions(String ocid, LocalDate date);

    /** 종합 랭킹(전체 월드)과 유니온 랭킹(같은 월드)의 순위. */
    RankingSnapshot ranking(String ocid, String characterName, String worldName, LocalDate date);
}

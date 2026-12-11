package com.maplerecap.history;

import com.maplerecap.domain.PotentialEvent;
import com.maplerecap.domain.StarforceEvent;

import java.time.LocalDate;
import java.util.List;

/**
 * 계정 단위 강화 기록 조회. 기록은 API 키를 발급한 넥슨 계정 것만 나오므로, 이용자 본인의 키를 받아서 부른다.
 */
public interface HistoryDataSource {

    /** 한 사람의 키로 묶인 조회 세션. 세션마다 호출 속도 제한을 따로 둔다. */
    Session open(String userApiKey);

    interface Session {

        List<StarforceEvent> starforce(LocalDate date);

        List<PotentialEvent> potential(LocalDate date);
    }
}

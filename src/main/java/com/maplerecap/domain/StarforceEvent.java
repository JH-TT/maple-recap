package com.maplerecap.domain;

import java.time.LocalDateTime;

/** 스타포스 강화 한 번. result는 넥슨 응답 원문 (예: 성공, 실패(유지), 실패(하락), 파괴). */
public record StarforceEvent(LocalDateTime at, String characterName, String item, String result,
                             int beforeStar, int afterStar) {

    public boolean isSuccess() {
        return result != null && result.contains("성공");
    }

    public boolean isDestroyed() {
        return result != null && result.contains("파괴");
    }
}

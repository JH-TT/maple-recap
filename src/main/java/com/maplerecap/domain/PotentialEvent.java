package com.maplerecap.domain;

import java.time.LocalDateTime;

/** 잠재능력 재설정(큐브 등) 한 번. type은 넥슨 응답 원문 (예: 잠재능력, 에디셔널 잠재능력). */
public record PotentialEvent(LocalDateTime at, String characterName, String item, String type,
                             boolean gradeUp, String gradeAfter) {
}

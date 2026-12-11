package com.maplerecap.source;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Lob;
import jakarta.persistence.Table;

import java.time.Instant;

/**
 * 넥슨 API에서 받아 추린 값 하나(캐릭터 스냅샷, 유니온, 챔피언, 랭킹, ocid)를 JSON으로 저장한다.
 * id는 "종류|ocid|날짜" 형태다. 지난 날짜의 데이터는 바뀌지 않으므로 다시 부르지 않기 위함이다.
 */
@Entity
@Table(name = "source_cache")
public class SourceCacheEntry {

    @Id
    @Column(length = 200)
    private String id;

    @Lob
    @Column
    private String payload;

    @Column(nullable = false)
    private Instant createdAt;

    protected SourceCacheEntry() {
    }

    public SourceCacheEntry(String id, String payload, Instant createdAt) {
        this.id = id;
        this.payload = payload;
        this.createdAt = createdAt;
    }

    public String getId() {
        return id;
    }

    /** 데이터가 없었던 경우(캐릭터 생성 전 등)는 "null". */
    public String getPayload() {
        return payload;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void update(String payload, Instant createdAt) {
        this.payload = payload;
        this.createdAt = createdAt;
    }
}

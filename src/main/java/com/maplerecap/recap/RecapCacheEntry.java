package com.maplerecap.recap;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Lob;
import jakarta.persistence.Table;

import java.time.Instant;

/** 계산이 끝난 리캡 JSON을 닉네임과 연도 단위로 저장한다. 같은 사람이 다시 볼 때 API를 다시 부르지 않기 위함이다. */
@Entity
@Table(name = "recap_cache")
public class RecapCacheEntry {

    @Id
    @Column(length = 64)
    private String id;

    @Lob
    @Column(nullable = false)
    private String payload;

    @Column(nullable = false)
    private Instant createdAt;

    protected RecapCacheEntry() {
    }

    public RecapCacheEntry(String id, String payload, Instant createdAt) {
        this.id = id;
        this.payload = payload;
        this.createdAt = createdAt;
    }

    public static String key(String nickname, int year) {
        return nickname + "|" + year;
    }

    public String getId() {
        return id;
    }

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

package com.maplerecap.config;

import dev.spiralmoon.maplestory.api.kms.MapleStoryApi;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;
import java.time.ZoneId;

@Configuration
public class NexonApiConfig {

    public static final ZoneId KST = ZoneId.of("Asia/Seoul");

    @Bean
    public MapleStoryApi mapleStoryApi(NexonApiProperties properties) {
        // 키가 없어도 앱은 뜨게 두고, 실제 호출 시점에 넥슨이 OPENAPI00005로 거절한다.
        return new MapleStoryApi(properties.hasApiKey() ? properties.apiKey() : "missing-api-key");
    }

    @Bean
    public Clock clock() {
        return Clock.system(KST);
    }
}

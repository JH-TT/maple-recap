package com.maplerecap.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * @param apiKey         넥슨 Open API 키. 환경 변수 NEXON_API_KEY로 넣는다. 코드에 적지 않는다.
 * @param callsPerSecond 초당 호출 한도. 개발 단계 5, 서비스 단계 500.
 */
@ConfigurationProperties(prefix = "nexon")
public record NexonApiProperties(String apiKey, int callsPerSecond) {

    public NexonApiProperties {
        if (callsPerSecond <= 0) {
            callsPerSecond = 5;
        }
    }

    public boolean hasApiKey() {
        return apiKey != null && !apiKey.isBlank();
    }
}

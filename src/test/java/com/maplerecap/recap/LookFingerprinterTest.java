package com.maplerecap.recap;

import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class LookFingerprinterTest {

    /** 주소는 달라도 이미지가 같으면 같은 지문이 나와야 코디 변화를 바르게 센다 */
    @Test
    void sameImageBytesGiveSameLookIdEvenWithDifferentUrls() {
        Map<String, String> images = Map.of(
                "a", "png-1",
                "b", "png-1",
                "c", "png-2");
        LookFingerprinter fingerprinter = new LookFingerprinter() {
            @Override
            protected byte[] download(String imageUrl) {
                String body = images.get(imageUrl);
                return body == null ? null : body.getBytes(StandardCharsets.UTF_8);
            }
        };

        assertThat(fingerprinter.fingerprint("a")).isEqualTo(fingerprinter.fingerprint("b")).hasSize(16);
        assertThat(fingerprinter.fingerprint("c")).isNotEqualTo(fingerprinter.fingerprint("a"));
        assertThat(fingerprinter.fingerprint("missing")).isNull();
        assertThat(fingerprinter.fingerprint(null)).isNull();
    }
}

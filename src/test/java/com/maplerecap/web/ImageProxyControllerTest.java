package com.maplerecap.web;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class ImageProxyControllerTest {

    @Test
    void 넥슨_정적_이미지_경로만_허용한다() {
        assertThat(ImageProxyController.allowedUri("https://open.api.nexon.com/static/maplestory/item/icon/KEPCJHPB")).isNotNull();
        assertThat(ImageProxyController.allowedUri("https://open.api.nexon.com/static/maplestory/character/look/ABC?action=A06&emotion=E02")).isNotNull();

        assertThat(ImageProxyController.allowedUri("http://open.api.nexon.com/static/maplestory/item/icon/A")).isNull();
        assertThat(ImageProxyController.allowedUri("https://evil.example.com/static/maplestory/a")).isNull();
        assertThat(ImageProxyController.allowedUri("https://open.api.nexon.com.evil.com/static/maplestory/a")).isNull();
        assertThat(ImageProxyController.allowedUri("https://user@open.api.nexon.com/static/maplestory/a")).isNull();
        assertThat(ImageProxyController.allowedUri("https://open.api.nexon.com:8443/static/maplestory/a")).isNull();
        assertThat(ImageProxyController.allowedUri("https://open.api.nexon.com/maplestory/v1/character/basic")).isNull();
        assertThat(ImageProxyController.allowedUri("https://open.api.nexon.com/static/maplestory/../../maplestory/v1/id")).isNull();
        assertThat(ImageProxyController.allowedUri("not a url")).isNull();
    }
}

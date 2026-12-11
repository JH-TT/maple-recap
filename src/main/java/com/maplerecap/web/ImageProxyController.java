package com.maplerecap.web;

import com.maplerecap.config.NexonApiProperties;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.io.IOException;
import java.net.ProxySelector;
import java.net.URI;
import java.net.URISyntaxException;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 넥슨 API의 캐릭터, 아이템, 심볼 이미지를 같은 출처로 내려준다.
 * 브라우저가 WebGL 텍스처로 쓰려면 CORS가 필요해서 서버가 대신 받아 온다.
 * 아무 주소나 받으면 SSRF가 되므로 넥슨 정적 이미지 경로만 허용한다.
 */
@RestController
@RequestMapping("/api/images")
public class ImageProxyController {

    static final String ALLOWED_HOST = "open.api.nexon.com";
    static final String ALLOWED_PATH_PREFIX = "/static/maplestory/";
    private static final int MAX_BYTES = 1024 * 1024;
    private static final int MAX_ENTRIES = 500;

    private final HttpClient client = HttpClient.newBuilder()
            .proxy(ProxySelector.getDefault())
            .connectTimeout(Duration.ofSeconds(5))
            .followRedirects(HttpClient.Redirect.NEVER)
            .build();
    private final NexonApiProperties properties;
    private final Map<String, CachedImage> cache = Collections.synchronizedMap(
            new LinkedHashMap<>(64, 0.75f, true) {
                @Override
                protected boolean removeEldestEntry(Map.Entry<String, CachedImage> eldest) {
                    return size() > MAX_ENTRIES;
                }
            });

    public ImageProxyController(NexonApiProperties properties) {
        this.properties = properties;
    }

    @GetMapping
    public ResponseEntity<byte[]> image(@RequestParam String url) throws InterruptedException {
        URI uri = allowedUri(url);
        if (uri == null) {
            return ResponseEntity.badRequest().build();
        }
        CachedImage image = cache.get(uri.toString());
        if (image == null) {
            image = fetch(uri);
            if (image == null) {
                return ResponseEntity.status(HttpStatus.BAD_GATEWAY).build();
            }
            cache.put(uri.toString(), image);
        }
        return ResponseEntity.ok()
                .contentType(image.contentType())
                .cacheControl(CacheControl.maxAge(Duration.ofDays(1)).cachePublic())
                .body(image.bytes());
    }

    public static URI allowedUri(String url) {
        try {
            URI uri = new URI(url);
            boolean ok = "https".equals(uri.getScheme())
                    && ALLOWED_HOST.equals(uri.getHost())
                    && uri.getPort() == -1
                    && uri.getUserInfo() == null
                    && uri.getPath() != null
                    && uri.getPath().startsWith(ALLOWED_PATH_PREFIX)
                    && !uri.getPath().contains("..");
            return ok ? uri : null;
        } catch (URISyntaxException e) {
            return null;
        }
    }

    private CachedImage fetch(URI uri) throws InterruptedException {
        HttpRequest.Builder request = HttpRequest.newBuilder(uri).timeout(Duration.ofSeconds(10)).GET();
        if (properties.hasApiKey()) {
            request.header("x-nxopen-api-key", properties.apiKey());
        }
        try {
            HttpResponse<byte[]> response = client.send(request.build(), HttpResponse.BodyHandlers.ofByteArray());
            String type = response.headers().firstValue("content-type").orElse("");
            if (response.statusCode() != 200 || !type.startsWith("image/") || response.body().length > MAX_BYTES) {
                return null;
            }
            return new CachedImage(MediaType.parseMediaType(type), response.body());
        } catch (IOException e) {
            return null;
        }
    }

    private record CachedImage(MediaType contentType, byte[] bytes) {
    }
}

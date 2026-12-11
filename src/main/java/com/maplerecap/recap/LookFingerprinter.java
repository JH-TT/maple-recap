package com.maplerecap.recap;

import com.maplerecap.web.ImageProxyController;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.net.ProxySelector;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Duration;
import java.util.HexFormat;
import java.util.List;

/**
 * 월말 캐릭터 이미지의 내용으로 지문을 만든다.
 * 캐릭터 이미지 주소는 겉모습이 그대로여도 달마다 바뀌어서, 코디 변화는 이미지 바이트를 비교해야 알 수 있다.
 * 넥슨 정적 이미지는 API 호출 한도에 들어가지 않는다.
 */
@Component
public class LookFingerprinter {

    private static final int MAX_BYTES = 1024 * 1024;

    private final HttpClient client = HttpClient.newBuilder()
            .proxy(ProxySelector.getDefault())
            .connectTimeout(Duration.ofSeconds(5))
            .followRedirects(HttpClient.Redirect.NEVER)
            .build();

    /** 대표 캐릭터의 월별 점에 lookId를 채운 사본. 이미지를 못 받은 달은 null로 둔다. */
    public Recap addLookIds(Recap recap) {
        if (recap.main() == null || recap.main().monthly() == null) {
            return recap;
        }
        List<Recap.MonthPoint> monthly = recap.main().monthly().stream()
                .map(p -> p.withLookId(fingerprint(p.imageUrl())))
                .toList();
        return recap.withMain(recap.main().withMonthly(monthly));
    }

    /** 이미지 바이트의 SHA-256 앞 16자리. 실패하면 null. */
    public String fingerprint(String imageUrl) {
        byte[] bytes = imageUrl == null ? null : download(imageUrl);
        if (bytes == null) {
            return null;
        }
        try {
            byte[] hash = MessageDigest.getInstance("SHA-256").digest(bytes);
            return HexFormat.of().formatHex(hash, 0, 8);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    protected byte[] download(String imageUrl) {
        URI uri = ImageProxyController.allowedUri(imageUrl);
        if (uri == null) {
            return null;
        }
        HttpRequest request = HttpRequest.newBuilder(uri).timeout(Duration.ofSeconds(10)).GET().build();
        try {
            HttpResponse<byte[]> response = client.send(request, HttpResponse.BodyHandlers.ofByteArray());
            String type = response.headers().firstValue("content-type").orElse("");
            if (response.statusCode() != 200 || !type.startsWith("image/") || response.body().length > MAX_BYTES) {
                return null;
            }
            return response.body();
        } catch (IOException e) {
            return null;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return null;
        }
    }
}

package com.maplerecap.source;

/**
 * 초당 호출 수를 넘지 않도록 호출 사이 간격을 맞추는 단순한 리미터.
 * 개발 단계 키는 초당 5회 제한이 있다.
 */
public class SimpleRateLimiter {

    private final long intervalNanos;
    private long nextAllowedAt = 0L;

    public SimpleRateLimiter(int callsPerSecond) {
        if (callsPerSecond <= 0) {
            throw new IllegalArgumentException("callsPerSecond must be positive");
        }
        this.intervalNanos = 1_000_000_000L / callsPerSecond;
    }

    public synchronized void acquire() {
        long now = System.nanoTime();
        if (now < nextAllowedAt) {
            long waitNanos = nextAllowedAt - now;
            try {
                Thread.sleep(waitNanos / 1_000_000, (int) (waitNanos % 1_000_000));
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new IllegalStateException("rate limiter interrupted", e);
            }
            now = System.nanoTime();
        }
        nextAllowedAt = Math.max(now, nextAllowedAt) + intervalNanos;
    }
}

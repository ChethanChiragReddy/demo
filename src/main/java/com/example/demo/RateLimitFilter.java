package com.example.demo;

import java.io.IOException;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

@Component
public class RateLimitFilter extends OncePerRequestFilter {

    private final int maxRequests;
    private final long windowNanos;
    private final ConcurrentHashMap<String, Window> windows = new ConcurrentHashMap<>();
    private final AtomicInteger requestsSinceCleanup = new AtomicInteger();

    public RateLimitFilter(
            @Value("${app.rate-limit.max-requests:100}") int maxRequests,
            @Value("${app.rate-limit.window-ms:60000}") long windowMillis) {
        if (maxRequests <= 0 || windowMillis <= 0) {
            throw new IllegalArgumentException("Rate limit and window must be positive");
        }
        this.maxRequests = maxRequests;
        this.windowNanos = TimeUnit.MILLISECONDS.toNanos(windowMillis);
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain) throws ServletException, IOException {
        long now = System.nanoTime();
        String clientId = request.getRemoteAddr();
        AtomicLong retryAfterSeconds = new AtomicLong();

        windows.compute(clientId, (key, window) -> {
            if (window == null || now - window.startedAtNanos >= windowNanos) {
                return new Window(now, 1);
            }
            if (window.requests < maxRequests) {
                window.requests++;
                return window;
            }
            long remainingNanos = windowNanos - (now - window.startedAtNanos);
            retryAfterSeconds.set(Math.max(1, remainingNanos / 1_000_000_000L
                    + (remainingNanos % 1_000_000_000L == 0 ? 0 : 1)));
            return window;
        });

        if (requestsSinceCleanup.incrementAndGet() % 256 == 0) {
            windows.entrySet().removeIf(entry ->
                    now - entry.getValue().startedAtNanos >= windowNanos);
        }

        if (retryAfterSeconds.get() > 0) {
            response.setStatus(HttpStatus.TOO_MANY_REQUESTS.value());
            response.setHeader("Retry-After", Long.toString(retryAfterSeconds.get()));
            return;
        }

        filterChain.doFilter(request, response);
    }

    private static final class Window {
        private final long startedAtNanos;
        private int requests;

        private Window(long startedAtNanos, int requests) {
            this.startedAtNanos = startedAtNanos;
            this.requests = requests;
        }
    }
}

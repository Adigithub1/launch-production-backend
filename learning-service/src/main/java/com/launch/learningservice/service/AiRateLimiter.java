package com.launch.learningservice.service;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

/** Per-student sliding window limiter so one student cannot burn the Gemini quota. In-memory, per instance. */
@Component
public class AiRateLimiter {

    private static final long WINDOW_MS = 60_000L;

    private final Map<Long, Deque<Long>> hits = new ConcurrentHashMap<>();

    @Value("${launch.ai.rate-limit-per-minute:20}")
    private int limitPerMinute;

    public void check(Long studentId) {
        long now = System.currentTimeMillis();
        Deque<Long> window = hits.computeIfAbsent(studentId, k -> new ArrayDeque<>());
        synchronized (window) {
            while (!window.isEmpty() && now - window.peekFirst() > WINDOW_MS) {
                window.pollFirst();
            }
            if (window.size() >= limitPerMinute) {
                throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS,
                        "Too many questions. Please wait a minute and try again.");
            }
            window.addLast(now);
        }
    }
}

package com.launch.interviewservice.game;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

/**
 * Fire-and-forget XP events for the LAUNCH game layer (gamification-service).
 *
 * - Never throws and never blocks the caller: a game problem can NEVER break a save/submit.
 * - Inside a transaction the event is sent only AFTER COMMIT, so XP is never given for something that rolled back.
 * - Needs two environment variables (otherwise it silently does nothing):
 *       GAME_INTERNAL_KEY   shared secret, same value as gamification-service
 *       GAME_SERVICE_URL    default http://localhost:8097
 * - No new Maven dependency: uses the JDK HttpClient.
 */
public final class GameEvents {

    private static final Logger log = LoggerFactory.getLogger(GameEvents.class);
    private static final HttpClient HTTP = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(2)).build();
    private static final String URL = env("GAME_SERVICE_URL", "http://localhost:8097");
    private static final String KEY = env("GAME_INTERNAL_KEY", "");

    private GameEvents() {}

    /**
     * @param eventType PROFILE_COMPLETED | TOPIC_COMPLETED | COURSE_COMPLETED | PROJECT_MILESTONE | PROJECT_VERIFIED | INTERVIEW_COMPLETED
     * @param studentId the student PROFILE id this service already uses
     * @param sourceId  unique id of the real action; the same id twice never gives XP twice
     * @param round     interviews only (APTITUDE | DOMAIN | MANAGERIAL | HR), otherwise null
     */
    public static void send(String eventType, Long studentId, String sourceId, String round) {
        if (KEY.isBlank() || eventType == null || studentId == null || sourceId == null) return;
        try {
            if (TransactionSynchronizationManager.isSynchronizationActive()) {
                TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                    @Override public void afterCommit() { post(eventType, studentId, sourceId, round); }
                });
            } else {
                post(eventType, studentId, sourceId, round);
            }
        } catch (Exception e) {
            log.debug("game event {} not sent: {}", eventType, e.getMessage());
        }
    }

    private static void post(String eventType, Long studentId, String sourceId, String round) {
        try {
            String json = "{\"eventType\":" + q(eventType) + ",\"studentId\":" + studentId
                + ",\"sourceId\":" + q(sourceId) + (round == null ? "" : ",\"round\":" + q(round)) + "}";
            HttpRequest req = HttpRequest.newBuilder(URI.create(URL + "/internal/events"))
                .timeout(Duration.ofSeconds(3))
                .header("Content-Type", "application/json")
                .header("X-Internal-Key", KEY)
                .POST(HttpRequest.BodyPublishers.ofString(json))
                .build();
            HTTP.sendAsync(req, HttpResponse.BodyHandlers.discarding()).whenComplete((res, ex) -> {
                if (ex != null) log.debug("game event {} not delivered: {}", eventType, ex.getMessage());
                else if (res.statusCode() >= 300) log.warn("game service answered {} for event {}", res.statusCode(), eventType);
            });
        } catch (Exception e) {
            log.debug("game event {} not sent: {}", eventType, e.getMessage());
        }
    }

    private static String q(String s) {
        StringBuilder b = new StringBuilder("\"");
        for (char c : s.toCharArray()) {
            switch (c) {
                case '"' -> b.append("\\\"");
                case '\\' -> b.append("\\\\");
                case '\n' -> b.append("\\n");
                case '\r' -> b.append("\\r");
                case '\t' -> b.append("\\t");
                default -> b.append(c < 0x20 ? " " : String.valueOf(c));
            }
        }
        return b.append('"').toString();
    }

    private static String env(String name, String fallback) {
        String v = System.getenv(name);
        return v == null || v.isBlank() ? fallback : v.trim();
    }
}

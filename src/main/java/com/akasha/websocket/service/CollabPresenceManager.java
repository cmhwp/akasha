package com.akasha.websocket.service;

import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class CollabPresenceManager {

    private static final Duration TTL = Duration.ofSeconds(40);

    // docId -> (userId -> lastSeen)
    private final Map<Long, Map<Long, Instant>> presence = new ConcurrentHashMap<>();

    public int touch(Long docId, Long userId) {
        if (docId == null || userId == null) {
            return 0;
        }
        Map<Long, Instant> users = presence.computeIfAbsent(docId, k -> new ConcurrentHashMap<>());
        Instant now = Instant.now();
        users.put(userId, now);
        cleanup(docId, now);
        return users.size();
    }

    public int getActiveCount(Long docId) {
        Instant now = Instant.now();
        cleanup(docId, now);
        Map<Long, Instant> users = presence.get(docId);
        return users == null ? 0 : users.size();
    }

    private void cleanup(Long docId, Instant now) {
        Map<Long, Instant> users = presence.get(docId);
        if (users == null || users.isEmpty()) {
            return;
        }
        Instant threshold = now.minus(TTL);
        users.entrySet().removeIf(e -> e.getValue().isBefore(threshold));
        if (users.isEmpty()) {
            presence.remove(docId);
        }
    }
}


package kr.thkim.technote.security;

import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class LoginAttemptService {

    private static final int MAX_USER_IP_ATTEMPTS = 5;
    private static final int MAX_IP_ATTEMPTS = 20;
    private static final long LOCK_WINDOW_SECONDS = 300L; // 5분
    private static final int PRUNE_THRESHOLD = 1000;

    private final Map<String, AttemptRecord> userIpAttempts = new ConcurrentHashMap<>();
    private final Map<String, AttemptRecord> ipAttempts = new ConcurrentHashMap<>();

    public boolean isBlocked(String ip, String username) {
        long now = Instant.now().getEpochSecond();
        pruneIfNeeded(now);

        if (isKeyBlocked(ipAttempts, safeIp(ip), MAX_IP_ATTEMPTS, now)) {
            return true;
        }
        String userKey = userIpKey(ip, username);
        return userKey != null && isKeyBlocked(userIpAttempts, userKey, MAX_USER_IP_ATTEMPTS, now);
    }

    public void recordFailure(String ip, String username) {
        long now = Instant.now().getEpochSecond();
        pruneIfNeeded(now);

        increment(ipAttempts, safeIp(ip), now);
        String userKey = userIpKey(ip, username);
        if (userKey != null) {
            increment(userIpAttempts, userKey, now);
        }
    }

    public void recordSuccess(String ip, String username) {
        String userKey = userIpKey(ip, username);
        if (userKey != null) {
            userIpAttempts.remove(userKey);
        }
    }

    private boolean isKeyBlocked(Map<String, AttemptRecord> map, String key, int maxAttempts, long now) {
        AttemptRecord record = map.get(key);
        if (record == null) {
            return false;
        }
        if (now - record.firstAttemptEpoch >= LOCK_WINDOW_SECONDS) {
            map.remove(key, record);
            return false;
        }
        return record.count >= maxAttempts;
    }

    private void increment(Map<String, AttemptRecord> map, String key, long now) {
        map.compute(key, (k, existing) -> {
            if (existing == null || now - existing.firstAttemptEpoch >= LOCK_WINDOW_SECONDS) {
                return new AttemptRecord(1, now);
            }
            return new AttemptRecord(existing.count + 1, existing.firstAttemptEpoch);
        });
    }

    private void pruneIfNeeded(long now) {
        if (userIpAttempts.size() > PRUNE_THRESHOLD) {
            userIpAttempts.entrySet().removeIf(e -> now - e.getValue().firstAttemptEpoch >= LOCK_WINDOW_SECONDS);
        }
        if (ipAttempts.size() > PRUNE_THRESHOLD) {
            ipAttempts.entrySet().removeIf(e -> now - e.getValue().firstAttemptEpoch >= LOCK_WINDOW_SECONDS);
        }
    }

    private String safeIp(String ip) {
        return (ip == null || ip.isBlank()) ? "unknown" : ip.trim();
    }

    private String userIpKey(String ip, String username) {
        if (username == null || username.isBlank()) {
            return null;
        }
        return safeIp(ip) + ":" + username.trim().toLowerCase();
    }

    private record AttemptRecord(int count, long firstAttemptEpoch) {
    }
}

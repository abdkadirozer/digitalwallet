package org.example.digitalwallet.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.example.digitalwallet.config.RateLimitProperties;
import org.example.digitalwallet.enums.Role;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.concurrent.TimeUnit;

@Service
@ConditionalOnProperty(name = "app.redis.enabled", havingValue = "true")
@RequiredArgsConstructor
@Slf4j
public class RateLimitService implements RateLimitingService {

    private final RedisTemplate<String, String> redisTemplate;

    private final RateLimitProperties rateLimitProperties;

    private static final String RATE_LIMIT_KEY_PREFIX = "rate_limit:";

    private static final int WINDOW_SIZE_MINUTES = 1;

    public boolean isAllowed(String clientId, Role userRole, String endpoint) {
        if (!rateLimitProperties.isEnabled()) {
            return true;
        }

        var limit = getRequestLimit(userRole);
        var key = buildKey(clientId, endpoint);

        try {
            var current = redisTemplate.opsForValue().get(key);
            var currentCount = current != null ? Integer.parseInt(current) : 0;

            if (currentCount >= limit) {
                log.warn(
                    "Rate limit exceeded for client: {}, endpoint: {}, current: {}, limit: {}",
                    clientId, endpoint, currentCount, limit
                );
                return false;
            }

            if (current == null) {
                redisTemplate.opsForValue().set(key, "1", Duration.ofMinutes(WINDOW_SIZE_MINUTES));
            } else {
                redisTemplate.opsForValue().increment(key);
            }

            log.debug(
                "Rate limit check passed for client: {}, endpoint: {}, current: {}/{}",
                clientId, endpoint, currentCount + 1, limit
            );
            return true;

        } catch (Exception e) {
            log.warn("Redis error in rate limiting for client: {}, endpoint: {} - failing open", clientId, endpoint);
            // Fail open - allow request if Redis is unavailable
            return true;
        }
    }

    public int getRemainingRequests(String clientId, Role userRole, String endpoint) {
        if (!rateLimitProperties.isEnabled()) {
            return getRequestLimit(userRole);
        }

        var limit = getRequestLimit(userRole);
        var key = buildKey(clientId, endpoint);

        try {
            var current = redisTemplate.opsForValue().get(key);
            var currentCount = current != null ? Integer.parseInt(current) : 0;
            return Math.max(0, limit - currentCount);
        } catch (Exception e) {
            log.warn("Redis error getting remaining requests for client: {}, endpoint: {} - returning limit", clientId, endpoint);
            return limit;
        }
    }

    public long getResetTime(String clientId, String endpoint) {
        var key = buildKey(clientId, endpoint);

        try {
            var ttl = redisTemplate.getExpire(key, TimeUnit.SECONDS);
            return ttl > 0 ? ttl : 0;
        } catch (Exception e) {
            log.warn("Redis error getting reset time for client: {}, endpoint: {} - returning default", clientId, endpoint);
            return 60; // Default 1 minute
        }
    }

    private int getRequestLimit(Role userRole) {
        if (userRole == null) {
            return rateLimitProperties.getAnonymous().getRequestsPerMinute();
        }

        return switch (userRole) {
            case EMPLOYEE -> rateLimitProperties.getEmployee().getRequestsPerMinute();
            case CUSTOMER -> rateLimitProperties.getCustomer().getRequestsPerMinute();
        };
    }

    private String buildKey(String clientId, String endpoint) {
        return RATE_LIMIT_KEY_PREFIX + clientId + ":" + endpoint + ":" + getCurrentMinute();
    }

    private long getCurrentMinute() {
        return System.currentTimeMillis() / (1000 * 60);
    }

}

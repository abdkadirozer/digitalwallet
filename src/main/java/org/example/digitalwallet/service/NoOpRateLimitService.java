package org.example.digitalwallet.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.example.digitalwallet.config.RateLimitProperties;
import org.example.digitalwallet.enums.Role;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

@Service
@ConditionalOnProperty(name = "app.redis.enabled", havingValue = "false", matchIfMissing = true)
@RequiredArgsConstructor
@Slf4j
public class NoOpRateLimitService implements RateLimitingService {

    private final RateLimitProperties rateLimitProperties;

    @Override
    public boolean isAllowed(String clientId, Role userRole, String endpoint) {
        if (!rateLimitProperties.isEnabled()) {
            return true;
        }

        log.debug("Rate limiting disabled (Redis not available) - allowing request for client: {}", clientId);
        return true; // Always allow when Redis is not available
    }

    @Override
    public int getRemainingRequests(String clientId, Role userRole, String endpoint) {
        return getRequestLimit(userRole);
    }

    @Override
    public long getResetTime(String clientId, String endpoint) {
        return 0; // No reset time when rate limiting is disabled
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
}
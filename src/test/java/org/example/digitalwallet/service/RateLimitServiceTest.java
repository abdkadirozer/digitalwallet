package org.example.digitalwallet.service;

import org.example.digitalwallet.config.RateLimitProperties;
import org.example.digitalwallet.enums.Role;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.ValueOperations;

import java.time.Duration;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class RateLimitServiceTest {

    @Mock
    private RedisTemplate<String, String> redisTemplate;

    @Mock
    private ValueOperations<String, String> valueOperations;

    @Test
    void shouldAllowFirstRequest() {
        // Given
        var rateLimitProperties = new RateLimitProperties();
        rateLimitProperties.setEnabled(true);
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        when(valueOperations.get(anyString())).thenReturn(null);

        var rateLimitService = new RateLimitService(redisTemplate, rateLimitProperties);

        // When
        var result = rateLimitService.isAllowed("client1", Role.CUSTOMER, "/api/wallets");

        // Then
        assertTrue(result);
        verify(valueOperations).set(anyString(), eq("1"), any(Duration.class));
    }

    @Test
    void shouldAllowRequestWithinLimit() {
        // Given
        var rateLimitProperties = new RateLimitProperties();
        rateLimitProperties.setEnabled(true);
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        when(valueOperations.get(anyString())).thenReturn("50");

        var rateLimitService = new RateLimitService(redisTemplate, rateLimitProperties);

        // When
        var result = rateLimitService.isAllowed("client1", Role.CUSTOMER, "/api/wallets");

        // Then
        assertTrue(result);
        verify(valueOperations).increment(anyString());
    }

    @Test
    void shouldRejectRequestWhenLimitExceeded() {
        // Given
        var rateLimitProperties = new RateLimitProperties();
        rateLimitProperties.setEnabled(true);
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        when(valueOperations.get(anyString())).thenReturn("100");

        var rateLimitService = new RateLimitService(redisTemplate, rateLimitProperties);

        // When
        var result = rateLimitService.isAllowed("client1", Role.CUSTOMER, "/api/wallets");

        // Then
        assertFalse(result);
        verify(valueOperations, never()).increment(anyString());
    }

    @Test
    void shouldAllowWhenRateLimitingDisabled() {
        // Given
        var rateLimitProperties = new RateLimitProperties();
        rateLimitProperties.setEnabled(false);

        var rateLimitService = new RateLimitService(redisTemplate, rateLimitProperties);

        // When
        var result = rateLimitService.isAllowed("client1", Role.CUSTOMER, "/api/wallets");

        // Then
        assertTrue(result);
    }

    @Test
    void shouldFailOpenWhenRedisThrowsException() {
        // Given
        var rateLimitProperties = new RateLimitProperties();
        rateLimitProperties.setEnabled(true);
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        when(valueOperations.get(anyString())).thenThrow(new RuntimeException("Redis error"));

        var rateLimitService = new RateLimitService(redisTemplate, rateLimitProperties);

        // When
        var result = rateLimitService.isAllowed("client1", Role.CUSTOMER, "/api/wallets");

        // Then
        assertTrue(result); // Should fail open
    }

    @Test
    void shouldCalculateRemainingRequestsCorrectly() {
        // Given
        var rateLimitProperties = new RateLimitProperties();
        rateLimitProperties.setEnabled(true);
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        when(valueOperations.get(anyString())).thenReturn("30");

        var rateLimitService = new RateLimitService(redisTemplate, rateLimitProperties);

        // When
        var remaining = rateLimitService.getRemainingRequests("client1", Role.CUSTOMER, "/api/wallets");

        // Then
        assertEquals(70, remaining); // 100 - 30 = 70
    }

}
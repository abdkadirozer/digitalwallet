package org.example.digitalwallet.config;

import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.cache.CacheManager;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.cache.concurrent.ConcurrentMapCacheManager;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.cache.RedisCacheConfiguration;
import org.springframework.data.redis.cache.RedisCacheManager;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.serializer.GenericJackson2JsonRedisSerializer;
import org.springframework.data.redis.serializer.RedisSerializationContext;
import org.springframework.data.redis.serializer.StringRedisSerializer;

import java.time.Duration;
import java.util.HashMap;
import java.util.Map;

@Configuration
@EnableCaching
@Slf4j
public class CacheConfig {

    public static final String WALLET_CACHE = "wallets";

    public static final String CUSTOMER_CACHE = "customers";

    public static final String TRANSACTION_CACHE = "transactions";

    public static final String WALLET_BALANCE_CACHE = "wallet-balances";

    @Bean
    @ConditionalOnProperty(name = "app.redis.enabled", havingValue = "true")
    public CacheManager redisCacheManager(RedisConnectionFactory connectionFactory) {
        log.info("Configuring Redis cache manager with custom TTL settings");

        RedisCacheConfiguration defaultConfig = RedisCacheConfiguration.defaultCacheConfig()
            .entryTtl(Duration.ofMinutes(10))
            .disableCachingNullValues()
            .serializeKeysWith(RedisSerializationContext.SerializationPair
                .fromSerializer(new StringRedisSerializer()))
            .serializeValuesWith(RedisSerializationContext.SerializationPair
                .fromSerializer(new GenericJackson2JsonRedisSerializer()));

        Map<String, RedisCacheConfiguration> cacheConfigurations = new HashMap<>();

        // Wallet data - cache for 5 minutes (frequently accessed, relatively static)
        cacheConfigurations.put(WALLET_CACHE, defaultConfig.entryTtl(Duration.ofMinutes(5)));

        // Customer data - cache for 15 minutes (less frequently changed)
        cacheConfigurations.put(CUSTOMER_CACHE, defaultConfig.entryTtl(Duration.ofMinutes(15)));

        // Transaction data - cache for 2 minutes (more dynamic data)
        cacheConfigurations.put(TRANSACTION_CACHE, defaultConfig.entryTtl(Duration.ofMinutes(2)));

        // Wallet balances - cache for 1 minute (highly dynamic financial data)
        cacheConfigurations.put(WALLET_BALANCE_CACHE, defaultConfig.entryTtl(Duration.ofMinutes(1)));

        return RedisCacheManager.builder(connectionFactory)
            .cacheDefaults(defaultConfig)
            .withInitialCacheConfigurations(cacheConfigurations)
            .build();
    }

    @Bean
    @ConditionalOnProperty(name = "app.redis.enabled", havingValue = "false", matchIfMissing = true)
    public CacheManager simpleCacheManager() {
        log.info("Configuring simple in-memory cache manager (Redis disabled)");
        return new ConcurrentMapCacheManager(
            WALLET_CACHE,
            CUSTOMER_CACHE,
            TRANSACTION_CACHE,
            WALLET_BALANCE_CACHE
        );
    }

}
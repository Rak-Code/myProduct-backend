package com.ecommerce.project.config;

import com.fasterxml.jackson.annotation.JsonTypeInfo;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.databind.jsontype.BasicPolymorphicTypeValidator;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.springframework.cache.CacheManager;
import org.springframework.cache.annotation.EnableCaching;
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
public class CacheConfig {

    /**
     * Redis Cache Configuration Strategy:
     * 
     * 1. products - Individual product cache (15 min TTL)
     *    - Frequently accessed, moderate update frequency
     * 
     * 2. allProducts - All products list cache (5 min TTL)
     *    - Heavy query, needs shorter TTL for inventory updates
     * 
     * 3. productsByCategory - Products filtered by category (10 min TTL)
     *    - Frequently accessed, moderate update frequency
     * 
     * 4. categories - Individual category cache (30 min TTL)
     *    - Very stable data, rarely changes
     * 
     * 5. allCategories - All categories list cache (30 min TTL)
     *    - Very stable data, rarely changes
     * 
     * 6. users - User profile cache (20 min TTL)
     *    - Frequently accessed, moderate update frequency
     * 
     * 7. productReviews - Reviews by product (10 min TTL)
     *    - Read-heavy, moderate update frequency
     * 
     * 8. userReviews - Reviews by user (10 min TTL)
     *    - Read-heavy, moderate update frequency
     */

    /**
     * Custom ObjectMapper for Redis serialization
     * Handles Java 8 date/time types and polymorphic types
     */
    @Bean
    public ObjectMapper redisObjectMapper() {
        ObjectMapper mapper = new ObjectMapper();
        
        // Register JavaTimeModule for Java 8 date/time support
        mapper.registerModule(new JavaTimeModule());
        
        // Disable writing dates as timestamps
        mapper.disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
        
        // Enable default typing for polymorphic deserialization
        // This allows proper deserialization of complex objects
        mapper.activateDefaultTyping(
            BasicPolymorphicTypeValidator.builder()
                .allowIfBaseType(Object.class)
                .build(),
            ObjectMapper.DefaultTyping.NON_FINAL,
            JsonTypeInfo.As.PROPERTY
        );
        
        return mapper;
    }

    /**
     * Redis Cache Manager with custom serialization
     */
    @Bean
    public CacheManager cacheManager(RedisConnectionFactory connectionFactory) {
        
        // Create custom JSON serializer with our ObjectMapper
        GenericJackson2JsonRedisSerializer jsonSerializer = 
            new GenericJackson2JsonRedisSerializer(redisObjectMapper());
        
        // Default cache configuration
        RedisCacheConfiguration defaultConfig = RedisCacheConfiguration.defaultCacheConfig()
                .entryTtl(Duration.ofMinutes(15))  // Default TTL: 15 minutes
                .serializeKeysWith(
                    RedisSerializationContext.SerializationPair.fromSerializer(new StringRedisSerializer())
                )
                .serializeValuesWith(
                    RedisSerializationContext.SerializationPair.fromSerializer(jsonSerializer)
                )
                .disableCachingNullValues();  // Don't cache null values
        
        // Custom configurations for specific caches
        Map<String, RedisCacheConfiguration> cacheConfigurations = new HashMap<>();
        
        // Products cache - 15 minutes
        cacheConfigurations.put("products", 
            defaultConfig.entryTtl(Duration.ofMinutes(15)));
        
        // All products cache - 5 minutes (shorter for inventory accuracy)
        cacheConfigurations.put("allProducts", 
            defaultConfig.entryTtl(Duration.ofMinutes(5)));
        
        // Products by category - 10 minutes
        cacheConfigurations.put("productsByCategory", 
            defaultConfig.entryTtl(Duration.ofMinutes(10)));
        
        // Categories cache - 30 minutes (very stable data)
        cacheConfigurations.put("categories", 
            defaultConfig.entryTtl(Duration.ofMinutes(30)));
        
        // All categories cache - 30 minutes
        cacheConfigurations.put("allCategories", 
            defaultConfig.entryTtl(Duration.ofMinutes(30)));
        
        // Users cache - 20 minutes
        cacheConfigurations.put("users", 
            defaultConfig.entryTtl(Duration.ofMinutes(20)));
        
        // Product reviews cache - 10 minutes
        cacheConfigurations.put("productReviews", 
            defaultConfig.entryTtl(Duration.ofMinutes(10)));
        
        // User reviews cache - 10 minutes
        cacheConfigurations.put("userReviews", 
            defaultConfig.entryTtl(Duration.ofMinutes(10)));
        
        return RedisCacheManager.builder(connectionFactory)
                .cacheDefaults(defaultConfig)
                .withInitialCacheConfigurations(cacheConfigurations)
                .transactionAware()  // Enable transaction support
                .build();
    }
}

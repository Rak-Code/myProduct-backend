package com.ecommerce.project.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.data.redis.cache.RedisCache;
import org.springframework.data.redis.connection.RedisConnection;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.*;

@RestController
@RequestMapping("/api/cache")
@RequiredArgsConstructor
@Slf4j
@Tag(name = "Cache Management", description = "Redis cache monitoring and management endpoints")
public class CacheManagementController {

    private final CacheManager cacheManager;
    private final RedisConnectionFactory redisConnectionFactory;
    private final RedisTemplate<String, Object> redisTemplate;

    @GetMapping("/stats")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Get cache statistics", description = "Returns statistics for all configured Redis caches")
    public ResponseEntity<Map<String, Object>> getCacheStats() {
        Map<String, Object> stats = new HashMap<>();
        Collection<String> cacheNames = cacheManager.getCacheNames();
        
        Map<String, Map<String, Object>> cacheInfo = new HashMap<>();
        for (String cacheName : cacheNames) {
            Cache cache = cacheManager.getCache(cacheName);
            if (cache != null) {
                Map<String, Object> info = new HashMap<>();
                info.put("status", "Active");
                info.put("type", "Redis");
                
                // Get cache size from Redis
                if (cache instanceof RedisCache) {
                    try {
                        Set<String> keys = redisTemplate.keys("ecommerce:cache:" + cacheName + "::*");
                        info.put("size", keys != null ? keys.size() : 0);
                    } catch (Exception e) {
                        log.warn("Could not get size for cache: {}", cacheName);
                        info.put("size", "N/A");
                    }
                }
                
                cacheInfo.put(cacheName, info);
            }
        }
        
        // Get Redis connection info
        try (RedisConnection connection = redisConnectionFactory.getConnection()) {
            Properties serverInfo = connection.serverCommands().info();
            stats.put("redisVersion", serverInfo.getProperty("redis_version", "Unknown"));
            stats.put("redisConnected", true);
        } catch (Exception e) {
            log.error("Could not connect to Redis: {}", e.getMessage());
            stats.put("redisConnected", false);
        }
        
        stats.put("totalCaches", cacheNames.size());
        stats.put("cacheNames", cacheNames);
        stats.put("cacheDetails", cacheInfo);
        
        log.info("Cache statistics requested - Total caches: {}", cacheNames.size());
        return ResponseEntity.ok(stats);
    }

    @DeleteMapping("/evict/{cacheName}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Evict specific cache", description = "Clears all entries from a specific Redis cache")
    public ResponseEntity<Map<String, String>> evictCache(@PathVariable String cacheName) {
        Cache cache = cacheManager.getCache(cacheName);
        
        if (cache == null) {
            log.warn("Attempted to evict non-existent cache: {}", cacheName);
            return ResponseEntity.badRequest()
                    .body(Map.of("error", "Cache not found: " + cacheName));
        }
        
        cache.clear();
        log.info("Redis cache evicted: {}", cacheName);
        
        return ResponseEntity.ok(Map.of(
                "message", "Cache evicted successfully",
                "cacheName", cacheName,
                "cacheType", "Redis"
        ));
    }

    @DeleteMapping("/evict-all")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Evict all caches", description = "Clears all entries from all Redis caches")
    public ResponseEntity<Map<String, Object>> evictAllCaches() {
        Collection<String> cacheNames = cacheManager.getCacheNames();
        List<String> evictedCaches = new ArrayList<>();
        
        for (String cacheName : cacheNames) {
            Cache cache = cacheManager.getCache(cacheName);
            if (cache != null) {
                cache.clear();
                evictedCaches.add(cacheName);
            }
        }
        
        log.info("All Redis caches evicted - Total: {}", evictedCaches.size());
        
        return ResponseEntity.ok(Map.of(
                "message", "All caches evicted successfully",
                "evictedCaches", evictedCaches,
                "totalEvicted", evictedCaches.size(),
                "cacheType", "Redis"
        ));
    }

    @GetMapping("/names")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Get all cache names", description = "Returns list of all configured Redis cache names")
    public ResponseEntity<Map<String, Object>> getCacheNames() {
        Collection<String> cacheNames = cacheManager.getCacheNames();
        
        return ResponseEntity.ok(Map.of(
                "cacheNames", cacheNames,
                "totalCaches", cacheNames.size(),
                "cacheType", "Redis"
        ));
    }

    @GetMapping("/health")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Check Redis health", description = "Checks if Redis connection is healthy")
    public ResponseEntity<Map<String, Object>> checkRedisHealth() {
        Map<String, Object> health = new HashMap<>();
        
        try (RedisConnection connection = redisConnectionFactory.getConnection()) {
            String pong = connection.ping();
            health.put("status", "UP");
            health.put("ping", pong);
            
            Properties info = connection.serverCommands().info();
            health.put("version", info.getProperty("redis_version", "Unknown"));
            health.put("uptime", info.getProperty("uptime_in_seconds", "Unknown"));
            health.put("connectedClients", info.getProperty("connected_clients", "Unknown"));
            
            log.info("Redis health check: UP");
            return ResponseEntity.ok(health);
        } catch (Exception e) {
            log.error("Redis health check failed: {}", e.getMessage());
            health.put("status", "DOWN");
            health.put("error", e.getMessage());
            return ResponseEntity.status(503).body(health);
        }
    }

    @GetMapping("/keys/{cacheName}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Get cache keys", description = "Returns all keys in a specific cache")
    public ResponseEntity<Map<String, Object>> getCacheKeys(@PathVariable String cacheName) {
        try {
            Set<String> keys = redisTemplate.keys("ecommerce:cache:" + cacheName + "::*");
            
            List<String> cleanKeys = new ArrayList<>();
            if (keys != null) {
                for (String key : keys) {
                    // Remove prefix to show clean keys
                    String cleanKey = key.replace("ecommerce:cache:" + cacheName + "::", "");
                    cleanKeys.add(cleanKey);
                }
            }
            
            return ResponseEntity.ok(Map.of(
                    "cacheName", cacheName,
                    "keys", cleanKeys,
                    "totalKeys", cleanKeys.size()
            ));
        } catch (Exception e) {
            log.error("Error getting keys for cache {}: {}", cacheName, e.getMessage());
            return ResponseEntity.status(500).body(Map.of(
                    "error", "Could not retrieve cache keys",
                    "message", e.getMessage()
            ));
        }
    }
}

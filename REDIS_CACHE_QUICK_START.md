# Redis Cache Quick Start Guide

## Prerequisites
- Java 21
- Maven
- Redis Server (local or cloud)

## Quick Setup (5 Minutes)

### Step 1: Install Redis

**Using Docker (Easiest):**
```bash
docker run -d --name redis-cache -p 6379:6379 redis:7-alpine
```

**Verify Redis is running:**
```bash
docker exec -it redis-cache redis-cli ping
# Should return: PONG
```

### Step 2: Configure Environment Variables

Update your `.env` file:
```properties
REDIS_HOST=localhost
REDIS_PORT=6379
REDIS_PASSWORD=
```

### Step 3: Build and Run Application

```bash
# Build the project
mvn clean install

# Run the application
mvn spring-boot:run
```

### Step 4: Verify Caching is Working

Check application logs for cache-related messages:
```
Fetching all products from database
Created product with ID: 123 - Cache invalidated
```

---

## Testing Cache Operations

### 1. Test Product Caching

**First Request (Cache Miss):**
```bash
curl -X GET http://localhost:8080/api/products/prod123 \
  -H "Authorization: Bearer YOUR_TOKEN"
```
Check logs: `Fetching product with ID: prod123 from database`

**Second Request (Cache Hit):**
```bash
curl -X GET http://localhost:8080/api/products/prod123 \
  -H "Authorization: Bearer YOUR_TOKEN"
```
No database log - served from Redis cache!

### 2. Monitor Redis Cache

**Connect to Redis CLI:**
```bash
docker exec -it redis-cache redis-cli
```

**View all cache keys:**
```redis
KEYS ecommerce:cache:*
```

**Get specific cache value:**
```redis
GET "ecommerce:cache:products::prod123"
```

**Check cache TTL:**
```redis
TTL "ecommerce:cache:products::prod123"
```

**Monitor Redis commands in real-time:**
```redis
MONITOR
```

### 3. Test Cache Invalidation

**Update a product:**
```bash
curl -X PUT http://localhost:8080/api/products/prod123 \
  -H "Authorization: Bearer YOUR_TOKEN" \
  -H "Content-Type: application/json" \
  -d '{...}'
```

Check logs: `Updated product prod123 - Cache updated`

**Verify cache was updated in Redis:**
```redis
GET "ecommerce:cache:products::prod123"
```

---

## Admin Cache Management

### Get Cache Statistics
```bash
curl -X GET http://localhost:8080/api/cache/stats \
  -H "Authorization: Bearer ADMIN_TOKEN"
```

**Response:**
```json
{
  "totalCaches": 8,
  "redisVersion": "7.0.0",
  "redisConnected": true,
  "cacheDetails": {
    "products": {
      "status": "Active",
      "type": "Redis",
      "size": 45
    }
  }
}
```

### Check Redis Health
```bash
curl -X GET http://localhost:8080/api/cache/health \
  -H "Authorization: Bearer ADMIN_TOKEN"
```

### Evict Specific Cache
```bash
curl -X DELETE http://localhost:8080/api/cache/evict/products \
  -H "Authorization: Bearer ADMIN_TOKEN"
```

### Evict All Caches
```bash
curl -X DELETE http://localhost:8080/api/cache/evict-all \
  -H "Authorization: Bearer ADMIN_TOKEN"
```

### View Cache Keys
```bash
curl -X GET http://localhost:8080/api/cache/keys/products \
  -H "Authorization: Bearer ADMIN_TOKEN"
```

---

## Cache Configuration Summary

| Cache Name | TTL | Purpose |
|------------|-----|---------|
| `products` | 15 min | Individual product details |
| `allProducts` | 5 min | Complete product list |
| `productsByCategory` | 10 min | Products filtered by category |
| `categories` | 30 min | Individual category details |
| `allCategories` | 30 min | Complete category list |
| `users` | 20 min | User profile information |
| `productReviews` | 10 min | Reviews for a product |
| `userReviews` | 10 min | Reviews by a user |

---

## Troubleshooting

### Issue: Cannot connect to Redis
**Solution:**
```bash
# Check if Redis is running
docker ps

# Check Redis logs
docker logs redis-cache

# Restart Redis
docker restart redis-cache
```

### Issue: Cache not working
**Solution:**
1. Check application logs for errors
2. Verify Redis connection in application.properties
3. Test Redis connection: `redis-cli ping`
4. Check if @EnableCaching is present in CacheConfig

### Issue: Serialization errors
**Solution:**
1. Check if DTOs are properly structured
2. Verify Jackson dependencies are present
3. Check CustomRedisSerializer logs
4. Ensure Java 8 date/time module is registered

### Issue: Stale data in cache
**Solution:**
1. Check TTL configuration
2. Verify cache eviction on updates
3. Manually evict cache: `DELETE /api/cache/evict/{cacheName}`

---

## Performance Monitoring

### Redis CLI Commands

**Check memory usage:**
```redis
INFO memory
```

**Check cache hit/miss ratio:**
```redis
INFO stats
```

**View slow queries:**
```redis
SLOWLOG GET 10
```

**Monitor cache size:**
```redis
DBSIZE
```

### Application Metrics

Enable Spring Boot Actuator for detailed metrics:

```properties
management.endpoints.web.exposure.include=health,metrics,caches
management.metrics.cache.instrument-cache=true
```

**Access metrics:**
```bash
# Cache metrics
curl http://localhost:8080/actuator/metrics/cache.gets

# Cache hit ratio
curl http://localhost:8080/actuator/metrics/cache.hit.ratio

# All caches
curl http://localhost:8080/actuator/caches
```

---

## Production Checklist

- [ ] Redis password configured
- [ ] SSL/TLS enabled for Redis connection
- [ ] Redis persistence enabled (RDB/AOF)
- [ ] Redis backup strategy in place
- [ ] Monitoring and alerting configured
- [ ] Cache eviction strategy tested
- [ ] Load testing completed
- [ ] Failover strategy documented
- [ ] Redis cluster/replication configured (if needed)
- [ ] Cache key naming conventions documented

---

## Next Steps

1. **Monitor Performance**: Track cache hit ratios and response times
2. **Tune TTL Values**: Adjust based on data change frequency
3. **Scale Redis**: Consider Redis Cluster for high availability
4. **Add Monitoring**: Integrate with Prometheus/Grafana
5. **Implement Cache Warming**: Pre-populate caches on startup
6. **Document Cache Strategy**: Keep team informed of caching decisions

---

## Useful Redis Commands

```redis
# View all keys
KEYS *

# Delete specific key
DEL "ecommerce:cache:products::prod123"

# Delete all cache keys
FLUSHDB

# Get key type
TYPE "ecommerce:cache:products::prod123"

# Get key TTL (in seconds)
TTL "ecommerce:cache:products::prod123"

# Set custom TTL
EXPIRE "ecommerce:cache:products::prod123" 600

# Get memory usage of key
MEMORY USAGE "ecommerce:cache:products::prod123"
```

---

## Support

For issues or questions:
1. Check application logs
2. Check Redis logs: `docker logs redis-cache`
3. Review CACHING_IMPLEMENTATION_GUIDE.md
4. Test Redis connection: `redis-cli ping`
5. Verify configuration in application.properties

Happy Caching! 🚀

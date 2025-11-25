#!/bin/bash

# Redis Cache Testing Script
# This script tests the Redis caching implementation

echo "=========================================="
echo "Redis Cache Testing Script"
echo "=========================================="
echo ""

# Colors for output
GREEN='\033[0;32m'
YELLOW='\033[1;33m'
RED='\033[0;31m'
NC='\033[0m' # No Color

# Configuration
BASE_URL="http://localhost:8080"
ADMIN_TOKEN="YOUR_ADMIN_TOKEN_HERE"

echo -e "${YELLOW}Step 1: Check Redis Connection${NC}"
docker exec redis-cache redis-cli ping
if [ $? -eq 0 ]; then
    echo -e "${GREEN}✓ Redis is running${NC}"
else
    echo -e "${RED}✗ Redis is not running. Start it with: docker run -d --name redis-cache -p 6379:6379 redis:7-alpine${NC}"
    exit 1
fi
echo ""

echo -e "${YELLOW}Step 2: Check Redis Health via API${NC}"
curl -s -X GET "$BASE_URL/api/cache/health" \
  -H "Authorization: Bearer $ADMIN_TOKEN" | jq '.'
echo ""

echo -e "${YELLOW}Step 3: Get Cache Statistics${NC}"
curl -s -X GET "$BASE_URL/api/cache/stats" \
  -H "Authorization: Bearer $ADMIN_TOKEN" | jq '.'
echo ""

echo -e "${YELLOW}Step 4: View All Cache Names${NC}"
curl -s -X GET "$BASE_URL/api/cache/names" \
  -H "Authorization: Bearer $ADMIN_TOKEN" | jq '.'
echo ""

echo -e "${YELLOW}Step 5: Monitor Redis Keys${NC}"
echo "Current cache keys in Redis:"
docker exec redis-cache redis-cli KEYS "ecommerce:cache:*"
echo ""

echo -e "${YELLOW}Step 6: Check Cache Size${NC}"
CACHE_COUNT=$(docker exec redis-cache redis-cli KEYS "ecommerce:cache:*" | wc -l)
echo "Total cached items: $CACHE_COUNT"
echo ""

echo -e "${YELLOW}Step 7: View Products Cache Keys${NC}"
curl -s -X GET "$BASE_URL/api/cache/keys/products" \
  -H "Authorization: Bearer $ADMIN_TOKEN" | jq '.'
echo ""

echo -e "${YELLOW}Step 8: Test Cache Eviction${NC}"
echo "Evicting 'products' cache..."
curl -s -X DELETE "$BASE_URL/api/cache/evict/products" \
  -H "Authorization: Bearer $ADMIN_TOKEN" | jq '.'
echo ""

echo -e "${YELLOW}Step 9: Verify Cache Was Evicted${NC}"
echo "Products cache keys after eviction:"
docker exec redis-cache redis-cli KEYS "ecommerce:cache:products::*"
echo ""

echo -e "${YELLOW}Step 10: Monitor Redis in Real-Time${NC}"
echo "Starting Redis MONITOR (press Ctrl+C to stop)..."
echo "Make some API requests to see cache operations..."
docker exec -it redis-cache redis-cli MONITOR

echo ""
echo -e "${GREEN}=========================================="
echo "Testing Complete!"
echo "==========================================${NC}"

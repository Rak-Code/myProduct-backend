@echo off
REM Redis Cache Testing Script for Windows
REM This script tests the Redis caching implementation

echo ==========================================
echo Redis Cache Testing Script
echo ==========================================
echo.

REM Configuration
set BASE_URL=http://localhost:8080
set ADMIN_TOKEN=YOUR_ADMIN_TOKEN_HERE

echo Step 1: Check Redis Connection
docker exec redis-cache redis-cli ping
if %errorlevel% equ 0 (
    echo [SUCCESS] Redis is running
) else (
    echo [ERROR] Redis is not running. Start it with: docker run -d --name redis-cache -p 6379:6379 redis:7-alpine
    exit /b 1
)
echo.

echo Step 2: Check Redis Health via API
curl -s -X GET "%BASE_URL%/api/cache/health" -H "Authorization: Bearer %ADMIN_TOKEN%"
echo.
echo.

echo Step 3: Get Cache Statistics
curl -s -X GET "%BASE_URL%/api/cache/stats" -H "Authorization: Bearer %ADMIN_TOKEN%"
echo.
echo.

echo Step 4: View All Cache Names
curl -s -X GET "%BASE_URL%/api/cache/names" -H "Authorization: Bearer %ADMIN_TOKEN%"
echo.
echo.

echo Step 5: Monitor Redis Keys
echo Current cache keys in Redis:
docker exec redis-cache redis-cli KEYS "ecommerce:cache:*"
echo.

echo Step 6: Check Cache Size
docker exec redis-cache redis-cli DBSIZE
echo.

echo Step 7: View Products Cache Keys
curl -s -X GET "%BASE_URL%/api/cache/keys/products" -H "Authorization: Bearer %ADMIN_TOKEN%"
echo.
echo.

echo Step 8: Test Cache Eviction
echo Evicting 'products' cache...
curl -s -X DELETE "%BASE_URL%/api/cache/evict/products" -H "Authorization: Bearer %ADMIN_TOKEN%"
echo.
echo.

echo Step 9: Verify Cache Was Evicted
echo Products cache keys after eviction:
docker exec redis-cache redis-cli KEYS "ecommerce:cache:products::*"
echo.

echo Step 10: View Redis Info
docker exec redis-cache redis-cli INFO stats
echo.

echo ==========================================
echo Testing Complete!
echo ==========================================
echo.
echo To monitor Redis in real-time, run:
echo docker exec -it redis-cache redis-cli MONITOR
echo.

pause

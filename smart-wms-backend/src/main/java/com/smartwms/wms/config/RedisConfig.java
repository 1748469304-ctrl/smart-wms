package com.smartwms.wms.config;

import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.Cache;
import org.springframework.cache.annotation.CachingConfigurer;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.cache.interceptor.CacheErrorHandler;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.boot.autoconfigure.cache.RedisCacheManagerBuilderCustomizer;

import java.time.Duration;

/**
 * Redis 缓存：看板等聚合查询结果缓存 30 秒。
 * Redis 故障时只记录日志并直接查库，不影响业务接口。
 */
@Slf4j
@Configuration
@EnableCaching
public class RedisConfig implements CachingConfigurer {

    @Bean
    public RedisCacheManagerBuilderCustomizer wmsCacheCustomizer() {
        return builder -> builder
                .cacheDefaults(org.springframework.data.redis.cache.RedisCacheConfiguration.defaultCacheConfig()
                        .entryTtl(Duration.ofSeconds(30))
                        .disableCachingNullValues())
                .withCacheConfiguration("dashboardStats", org.springframework.data.redis.cache.RedisCacheConfiguration
                        .defaultCacheConfig().entryTtl(Duration.ofSeconds(30)).disableCachingNullValues());
    }

    @Override
    public CacheErrorHandler errorHandler() {
        return new CacheErrorHandler() {
            @Override
            public void handleCacheGetError(RuntimeException e, Cache cache, Object key) {
                log.warn("缓存读取失败，改为查库：cache={} {}", cache.getName(), String.valueOf(e.getMessage()));
            }

            @Override
            public void handleCachePutError(RuntimeException e, Cache cache, Object key, Object value) {
                log.warn("缓存写入失败：cache={} {}", cache.getName(), String.valueOf(e.getMessage()));
            }

            @Override
            public void handleCacheEvictError(RuntimeException e, Cache cache, Object key) {
                log.warn("缓存清除失败：cache={} {}", cache.getName(), String.valueOf(e.getMessage()));
            }

            @Override
            public void handleCacheClearError(RuntimeException e, Cache cache) {
                log.warn("缓存清空失败：cache={} {}", cache.getName(), String.valueOf(e.getMessage()));
            }
        };
    }
}

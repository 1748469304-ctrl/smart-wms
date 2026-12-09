package com.smartwms.wms.service;

import com.smartwms.wms.common.exception.BizException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.List;
import java.util.UUID;
import java.util.function.Supplier;

/**
 * 分布式锁：SET key token NX PX ttl，释放时用 Lua 校验 token 再删除（只删自己的锁）。
 * Redis 不可用时降级为「不加锁继续执行」，由数据库条件更新保证正确性。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class RedisLockService {

    private static final DefaultRedisScript<Long> UNLOCK = new DefaultRedisScript<>(
            "if redis.call('get', KEYS[1]) == ARGV[1] then return redis.call('del', KEYS[1]) else return 0 end", Long.class);

    private final StringRedisTemplate redisTemplate;

    /** 拿到锁后执行 action；拿不到锁抛业务异常；Redis 异常时降级执行 */
    public <T> T withLock(String key, int ttlSeconds, Supplier<T> action) {
        String token = UUID.randomUUID().toString();
        boolean locked;
        try {
            locked = Boolean.TRUE.equals(redisTemplate.opsForValue()
                    .setIfAbsent(key, token, Duration.ofSeconds(ttlSeconds)));
        } catch (Exception e) {
            log.warn("Redis 不可用，分布式锁降级为数据库保护：key={} {}", key, String.valueOf(e.getMessage()));
            locked = true;
            token = null;
        }
        if (!locked) {
            throw new BizException("该单据正在被其他操作处理，请稍后重试");
        }
        try {
            return action.get();
        } finally {
            if (token != null) {
                try {
                    redisTemplate.execute(UNLOCK, List.of(key), token);
                } catch (Exception e) {
                    log.warn("释放分布式锁失败（到期后自动清除）：key={} {}", key, String.valueOf(e.getMessage()));
                }
            }
        }
    }
}

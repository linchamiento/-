package com.shengxu.service;

import com.shengxu.utils.BusinessException;
import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.List;

@Service
public class RateLimitService {
    private static final Logger log = LoggerFactory.getLogger(RateLimitService.class);
    private static final DefaultRedisScript<Long> INCREMENT_WITH_TTL = new DefaultRedisScript<>(
            "local c = redis.call('INCR', KEYS[1]); " +
            "if c == 1 then redis.call('PEXPIRE', KEYS[1], ARGV[1]); end; " +
            "return c;",
            Long.class
    );

    private final StringRedisTemplate redis;

    public RateLimitService(StringRedisTemplate redis) {
        this.redis = redis;
    }

    public void check(String scope, String subject, int limit, Duration window) {
        if (limit <= 0 || window == null || window.isZero() || window.isNegative()) {
            return;
        }
        String safeSubject = (subject == null || subject.isBlank()) ? "anonymous" : subject;
        String key = "rl:" + scope + ":" + safeSubject;
        Long count;
        try {
            count = redis.execute(INCREMENT_WITH_TTL, List.of(key), String.valueOf(window.toMillis()));
        } catch (Exception e) {
            log.warn("Rate limit Redis check failed scope={} type={} message={}",
                    scope, e.getClass().getSimpleName(), e.getMessage());
            return;
        }
        if (count != null && count > limit) {
            throw new BusinessException(HttpStatus.TOO_MANY_REQUESTS, "请求过于频繁，请稍后再试");
        }
    }

    public String clientIp(HttpServletRequest request) {
        if (request == null) {
            return "unknown";
        }
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            int comma = forwarded.indexOf(',');
            String first = (comma >= 0 ? forwarded.substring(0, comma) : forwarded).trim();
            if (!first.isEmpty()) {
                return first;
            }
        }
        String realIp = request.getHeader("X-Real-IP");
        if (realIp != null && !realIp.isBlank()) {
            return realIp.trim();
        }
        return request.getRemoteAddr();
    }
}

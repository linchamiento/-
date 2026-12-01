package com.shengxu.config;

import com.shengxu.utils.JwtUtils;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;
import java.util.Locale;

@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {
    private static final Logger log = LoggerFactory.getLogger(JwtAuthenticationFilter.class);
    private final JwtUtils jwt;
    private final StringRedisTemplate redis;

    public JwtAuthenticationFilter(JwtUtils jwt, StringRedisTemplate redis) {
        this.jwt = jwt;
        this.redis = redis;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest req, HttpServletResponse res, FilterChain chain)
            throws ServletException, IOException {
        Cookie[] cookies = req.getCookies();
        if (cookies != null) {
            for (Cookie c : cookies) {
                if ("SHENGXU_TOKEN".equals(c.getName())) {
                    authenticateToken(c.getValue());
                    break;
                }
            }
        }
        chain.doFilter(req, res);
    }

    private void authenticateToken(String tokenValue) {
        try {
            Claims claims = jwt.parse(tokenValue);
            if (Boolean.TRUE.equals(redis.hasKey("session:" + claims.getId()))) {
                String rawRole = claims.get("role", String.class);
                String role = (rawRole == null || rawRole.isBlank()) ? "USER" : rawRole.trim().toUpperCase(Locale.ROOT);
                var authorities = List.of(new SimpleGrantedAuthority("ROLE_" + role));
                SecurityContextHolder.getContext().setAuthentication(
                        new UsernamePasswordAuthenticationToken(Long.valueOf(claims.getSubject()), null, authorities));
            }
        } catch (JwtException | IllegalArgumentException ignored) {
            // Invalid or expired JWT token; leave unauthenticated
        } catch (Exception e) {
            log.warn("JWT session lookup failed type={} message={}", e.getClass().getSimpleName(), e.getMessage());
        }
    }
}

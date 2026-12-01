package com.shengxu.utils;

import io.jsonwebtoken.Claims;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class JwtUtilsTest {
    @Test
    void failsFastWhenSecretIsShorterThan32Bytes() {
        assertThrows(IllegalStateException.class, () -> new JwtUtils("short-secret", 3600));
        assertThrows(IllegalStateException.class, () -> new JwtUtils("", 3600));
    }

    @Test
    void createsAndParsesTokenWithUserIdJtiAndRole() {
        JwtUtils utils = new JwtUtils("0123456789abcdef0123456789abcdef-extra-entropy", 3600);
        JwtUtils.Token token = utils.create(42L, "ADMIN");
        assertNotNull(token.value());
        assertNotNull(token.jti());

        Claims claims = utils.parse(token.value());
        assertEquals("42", claims.getSubject());
        assertEquals(token.jti(), claims.getId());
        assertEquals("ADMIN", claims.get("role", String.class));
    }

    @Test
    void defaultsBlankRoleToUser() {
        JwtUtils utils = new JwtUtils("0123456789abcdef0123456789abcdef", 3600);
        Claims claims = utils.parse(utils.create(7L, null).value());
        assertEquals("USER", claims.get("role", String.class));
    }
}

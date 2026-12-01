package com.shengxu.service;

import com.shengxu.utils.BusinessException;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

import static org.junit.jupiter.api.Assertions.*;

class SunoOperationCatalogTest {
    private final SunoOperationCatalog catalog = new SunoOperationCatalog();

    @Test
    void matchesExactHttpMethodOnly() {
        var listGet = catalog.resolve("get", "/api/music/voice-profile/list");
        assertFalse(listGet.adminOnly());

        var listPost = catalog.resolve("POST", "/api/music/voice-profile/list");
        assertFalse(listPost.adminOnly());

        BusinessException badMethod = assertThrows(BusinessException.class,
                () -> catalog.resolve("DELETE", "/api/music/voice-profile/list"));
        assertEquals(HttpStatus.BAD_REQUEST, badMethod.status());

        // Must not match substring "ET" inside "GET"
        BusinessException substringMethod = assertThrows(BusinessException.class,
                () -> catalog.resolve("ET", "/api/music/voice-profile/list"));
        assertEquals(HttpStatus.BAD_REQUEST, substringMethod.status());
    }

    @Test
    void rejectsPathTraversalAndEncodedSeparators() {
        for (String badPath : new String[]{
                "/api/music/songs/..",
                "/api/music/songs/%2e%2e",
                "/api/music/songs/foo%2fbar",
                "api/user/balance",
                "/api/user/balance?x=1"
        }) {
            BusinessException ex = assertThrows(BusinessException.class, () -> catalog.resolve("GET", badPath));
            assertEquals(HttpStatus.BAD_REQUEST, ex.status(), "Expected 400 for path: " + badPath);
        }
    }

    @Test
    void enforcesStudioAllowlistAndMarksPaidOrTenantEndpointsAdminOnly() {
        assertFalse(catalog.resolve("POST", "/api/prompts/suggestions").adminOnly());
        assertFalse(catalog.resolve("POST", "/api/music/boost-style").adminOnly());
        assertFalse(catalog.resolve("POST", "/api/lyrics/generate").adminOnly());
        assertFalse(catalog.resolve("POST", "/api/create-ui/music/upload-source").adminOnly());
        assertFalse(catalog.resolve("POST", "/api/music/enhanced-upload").adminOnly());
        assertFalse(catalog.resolve("GET", "/api/music/enhanced-upload/task-123").adminOnly());
        assertFalse(catalog.resolve("POST", "/api/music/voice-profile/create").adminOnly());
        assertFalse(catalog.resolve("POST", "/api/music/voice-profile/create-from-clip").adminOnly());

        assertTrue(catalog.resolve("GET", "/api/user/balance").adminOnly());
        assertTrue(catalog.resolve("POST", "/api/music/create").adminOnly());
        assertTrue(catalog.resolve("POST", "/api/music/create/custom").adminOnly());
        assertTrue(catalog.resolve("GET", "/api/music/songs").adminOnly());
        assertTrue(catalog.resolve("POST", "/api/create-ui/music/delete").adminOnly());
        assertTrue(catalog.resolve("POST", "/api/music/voice-profile/delete").adminOnly());
    }
}

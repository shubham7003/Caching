package com.example.catching_proxy;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CacheServiceTests {

    @TempDir
    Path cacheDir;

    private CacheService cache;

    @BeforeEach
    void setUp() throws IOException {
        cache = new CacheService(cacheDir.toString());
    }

    @Test
    void keyForIsDeterministicAndIncludesMethodAndUrl() {
        String key = CacheService.keyFor("GET", "https://example.com/items");

        assertEquals(key, CacheService.keyFor("GET", "https://example.com/items"));
        assertFalse(key.equals(CacheService.keyFor("POST", "https://example.com/items")));
        assertFalse(key.equals(CacheService.keyFor("GET", "https://example.com/other")));
    }

    @Test
    void putAndGetRoundTripResponse() {
        String key = CacheService.keyFor("GET", "https://example.com/items");
        byte[] body = "cached response".getBytes();
        CachedResponse response = new CachedResponse(200, Map.of("Content-Type", List.of("text/plain")), body);

        cache.put(key, response);

        Optional<CachedResponse> result = cache.get(key);
        assertTrue(result.isPresent());
        assertEquals(200, result.get().status());
        assertEquals(response.headers(), result.get().headers());
        assertArrayEquals(body, result.get().body());
    }

    @Test
    void getReturnsEmptyWhenEntryDoesNotExist() {
        assertTrue(cache.get("missing-entry").isEmpty());
    }

    @Test
    void clearRemovesCacheEntriesOnly() throws IOException {
        String key = CacheService.keyFor("GET", "https://example.com/items");
        cache.put(key, new CachedResponse(200, Map.of(), new byte[0]));
        Path unrelatedFile = Files.writeString(cacheDir.resolve("keep.txt"), "keep");

        assertEquals(1, cache.clear());

        assertTrue(cache.get(key).isEmpty());
        assertTrue(Files.exists(unrelatedFile));
    }
}

package test.java.com.urlshortener;

import main.java.com.urlshortener.util.UrlShortener;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class UrlShortenerTest {

    @Test
    void testGenerateShortCode_NotNull() {
        String url = "https://example.com";
        UUID userId = UUID.randomUUID();

        String shortCode = UrlShortener.generateShortCode(url, userId, 6);

        assertNotNull(shortCode);
    }

    @Test
    void testGenerateShortCode_CorrectLength() {
        String url = "https://example.com";
        UUID userId = UUID.randomUUID();
        int length = 8;

        String shortCode = UrlShortener.generateShortCode(url, userId, length);

        assertEquals(length, shortCode.length());
    }

    @Test
    void testGenerateShortCode_DifferentForDifferentUsers() {
        String url = "https://example.com";
        UUID user1 = UUID.randomUUID();
        UUID user2 = UUID.randomUUID();

        String code1 = UrlShortener.generateShortCode(url, user1, 6);
        String code2 = UrlShortener.generateShortCode(url, user2, 6);

        assertNotEquals(code1, code2, "Different users should get different short codes for same URL");
    }

    @Test
    void testGenerateShortCode_SameForSameUserAndUrl() {
        String url = "https://example.com";
        UUID userId = UUID.randomUUID();

        String code1 = UrlShortener.generateShortCode(url, userId, 6);
        String code2 = UrlShortener.generateShortCode(url, userId, 6);

        assertEquals(code1, code2, "Same user and URL should produce same short code");
    }

    @Test
    void testGenerateShortCode_UniquenessForMultipleUrls() {
        UUID userId = UUID.randomUUID();
        Set<String> codes = new HashSet<>();

        for (int i = 0; i < 100; i++) {
            String url = "https://example" + i + ".com";
            String code = UrlShortener.generateShortCode(url, userId, 6);
            codes.add(code);
        }

        assertEquals(100, codes.size(), "All generated codes should be unique");
    }

    @Test
    void testIsValidUrl_ValidHttp() {
        assertTrue(UrlShortener.isValidUrl("http://example.com"));
    }

    @Test
    void testIsValidUrl_ValidHttps() {
        assertTrue(UrlShortener.isValidUrl("https://example.com"));
    }

    @Test
    void testIsValidUrl_InvalidNoProtocol() {
        assertFalse(UrlShortener.isValidUrl("example.com"));
    }

    @Test
    void testIsValidUrl_InvalidNull() {
        assertFalse(UrlShortener.isValidUrl(null));
    }

    @Test
    void testIsValidUrl_InvalidEmpty() {
        assertFalse(UrlShortener.isValidUrl(""));
    }

    @Test
    void testIsValidUrl_InvalidWhitespace() {
        assertFalse(UrlShortener.isValidUrl("   "));
    }

    @Test
    void testIsValidUrl_CaseInsensitive() {
        assertTrue(UrlShortener.isValidUrl("HTTP://EXAMPLE.COM"));
        assertTrue(UrlShortener.isValidUrl("HTTPS://EXAMPLE.COM"));
    }
}
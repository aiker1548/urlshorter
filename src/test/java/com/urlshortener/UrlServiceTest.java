package test.java.com.urlshortener;

import main.java.com.urlshortener.model.ShortUrl;
import main.java.com.urlshortener.service.UrlService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class UrlServiceTest {
    private UrlService urlService;
    private UUID testUserId;

    @BeforeEach
    void setUp() {
        urlService = new UrlService();
        testUserId = UUID.randomUUID();
    }

    @Test
    void testCreateShortUrl_Success() {
        String originalUrl = "https://example.com";

        ShortUrl shortUrl = urlService.createShortUrl(originalUrl, testUserId, null);

        assertNotNull(shortUrl);
        assertEquals(originalUrl, shortUrl.getOriginalUrl());
        assertEquals(testUserId, shortUrl.getUserId());
    }

    @Test
    void testCreateShortUrl_WithCustomLimit() {
        String originalUrl = "https://example.com";
        int customLimit = 5;

        ShortUrl shortUrl = urlService.createShortUrl(originalUrl, testUserId, customLimit);

        assertEquals(customLimit, shortUrl.getClickLimit());
    }

    @Test
    void testCreateShortUrl_InvalidUrl() {
        assertThrows(IllegalArgumentException.class, () -> {
            urlService.createShortUrl("invalid-url", testUserId, null);
        });
    }

    @Test
    void testCreateShortUrl_DifferentUsersGetDifferentCodes() {
        String url = "https://example.com";
        UUID user1 = UUID.randomUUID();
        UUID user2 = UUID.randomUUID();

        ShortUrl url1 = urlService.createShortUrl(url, user1, null);
        ShortUrl url2 = urlService.createShortUrl(url, user2, null);

        assertNotEquals(url1.getShortCode(), url2.getShortCode());
    }

    @Test
    void testRedirect_Success() {
        String originalUrl = "https://example.com";
        ShortUrl shortUrl = urlService.createShortUrl(originalUrl, testUserId, 5);

        UrlService.RedirectResult result = urlService.redirect(shortUrl.getShortCode());

        assertTrue(result.isSuccess());
        assertEquals(originalUrl, result.getOriginalUrl());
    }

    @Test
    void testRedirect_NotFound() {
        UrlService.RedirectResult result = urlService.redirect("nonexistent");

        assertFalse(result.isSuccess());
        assertTrue(result.getMessage().contains("not found"));
    }

    @Test
    void testRedirect_ClickLimitReached() {
        String originalUrl = "https://example.com";
        ShortUrl shortUrl = urlService.createShortUrl(originalUrl, testUserId, 2);

        // First click
        UrlService.RedirectResult result1 = urlService.redirect(shortUrl.getShortCode());
        assertTrue(result1.isSuccess());

        // Second click
        UrlService.RedirectResult result2 = urlService.redirect(shortUrl.getShortCode());
        assertTrue(result2.isSuccess());

        // Third click should fail
        UrlService.RedirectResult result3 = urlService.redirect(shortUrl.getShortCode());
        assertFalse(result3.isSuccess());
        assertTrue(result3.getMessage().contains("limit"));
    }

    @Test
    void testGetUserUrls() {
        String url1 = "https://example1.com";
        String url2 = "https://example2.com";

        urlService.createShortUrl(url1, testUserId, null);
        urlService.createShortUrl(url2, testUserId, null);

        List<ShortUrl> userUrls = urlService.getUserUrls(testUserId);

        assertEquals(2, userUrls.size());
    }

    @Test
    void testGetUserUrls_EmptyForNewUser() {
        UUID newUserId = UUID.randomUUID();

        List<ShortUrl> userUrls = urlService.getUserUrls(newUserId);

        assertTrue(userUrls.isEmpty());
    }

    @Test
    void testDeleteUrl_Success() {
        String url = "https://example.com";
        ShortUrl shortUrl = urlService.createShortUrl(url, testUserId, null);

        boolean deleted = urlService.deleteUrl(shortUrl.getShortCode(), testUserId);

        assertTrue(deleted);
    }

    @Test
    void testDeleteUrl_NotFound() {
        boolean deleted = urlService.deleteUrl("nonexistent", testUserId);

        assertFalse(deleted);
    }

    @Test
    void testDeleteUrl_AccessDenied() {
        String url = "https://example.com";
        ShortUrl shortUrl = urlService.createShortUrl(url, testUserId, null);
        UUID anotherUser = UUID.randomUUID();

        assertThrows(SecurityException.class, () -> {
            urlService.deleteUrl(shortUrl.getShortCode(), anotherUser);
        });
    }

    @Test
    void testUpdateClickLimit_Success() {
        String url = "https://example.com";
        ShortUrl shortUrl = urlService.createShortUrl(url, testUserId, 10);

        boolean updated = urlService.updateClickLimit(shortUrl.getShortCode(), testUserId, 20);

        assertTrue(updated);
        assertEquals(20, shortUrl.getClickLimit());
    }

    @Test
    void testUpdateClickLimit_AccessDenied() {
        String url = "https://example.com";
        ShortUrl shortUrl = urlService.createShortUrl(url, testUserId, 10);
        UUID anotherUser = UUID.randomUUID();

        assertThrows(SecurityException.class, () -> {
            urlService.updateClickLimit(shortUrl.getShortCode(), anotherUser, 20);
        });
    }

    @Test
    void testUpdateClickLimit_InvalidLimit() {
        String url = "https://example.com";
        ShortUrl shortUrl = urlService.createShortUrl(url, testUserId, 10);

        assertThrows(IllegalArgumentException.class, () -> {
            urlService.updateClickLimit(shortUrl.getShortCode(), testUserId, -5);
        });
    }

    @Test
    void testGetUrlInfo() {
        String url = "https://example.com";
        ShortUrl created = urlService.createShortUrl(url, testUserId, null);

        var info = urlService.getUrlInfo(created.getShortCode());

        assertTrue(info.isPresent());
        assertEquals(url, info.get().getOriginalUrl());
    }

    @Test
    void testMultipleUsersCanCreateMultipleLinks() {
        UUID user1 = UUID.randomUUID();
        UUID user2 = UUID.randomUUID();

        urlService.createShortUrl("https://site1.com", user1, null);
        urlService.createShortUrl("https://site2.com", user1, null);
        urlService.createShortUrl("https://site3.com", user2, null);

        assertEquals(2, urlService.getUserUrls(user1).size());
        assertEquals(1, urlService.getUserUrls(user2).size());
    }
}
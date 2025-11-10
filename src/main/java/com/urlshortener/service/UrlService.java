package main.java.com.urlshortener.service;

import main.java.com.urlshortener.config.AppConfig;
import main.java.com.urlshortener.model.ShortUrl;
import main.java.com.urlshortener.repository.UrlRepository;
import main.java.com.urlshortener.util.UrlShortener;

import java.awt.Desktop;
import java.net.URI;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

public class UrlService {
    private final UrlRepository repository;
    private final AppConfig config;
    private final ScheduledExecutorService cleanupScheduler;

    public UrlService() {
        this.repository = new UrlRepository();
        this.config = AppConfig.getInstance();
        this.cleanupScheduler = Executors.newSingleThreadScheduledExecutor();
        startCleanupScheduler();
    }

    /**
     * Создание короткой ссылки
     */
    public ShortUrl createShortUrl(String originalUrl, UUID userId, Integer customClickLimit) {
        if (!UrlShortener.isValidUrl(originalUrl)) {
            throw new IllegalArgumentException("Invalid URL format. Must start with http:// or https://");
        }

        int clickLimit = customClickLimit != null ? customClickLimit : config.getDefaultClickLimit();

        String shortCode = UrlShortener.generateShortCode(
                originalUrl, userId, config.getShortUrlLength()
        );

        LocalDateTime now = LocalDateTime.now();
        LocalDateTime expiresAt = now.plusSeconds(config.getLinkTtlSeconds());

        ShortUrl shortUrl = new ShortUrl(
                shortCode, originalUrl, userId, now, expiresAt, clickLimit
        );

        repository.save(shortUrl);
        return shortUrl;
    }

    /**
     * Переход по короткой ссылке (с редиректом в браузер)
     */
    public RedirectResult redirect(String shortCode) {
        Optional<ShortUrl> urlOpt = repository.findByShortCode(shortCode);

        if (urlOpt.isEmpty()) {
            return new RedirectResult(false, "Short URL not found", null);
        }

        ShortUrl shortUrl = urlOpt.get();

        // Проверка срока действия
        if (shortUrl.isExpired()) {
            repository.delete(shortCode);
            return new RedirectResult(false, "Link has expired", null);
        }

        // Проверка лимита кликов
        if (!shortUrl.isActive()) {
            return new RedirectResult(false, "Click limit reached", null);
        }

        // Инкремент счетчика
        if (!shortUrl.incrementClick()) {
            return new RedirectResult(false, "Click limit reached", null);
        }

        // Открываем в браузере
        try {
            if (Desktop.isDesktopSupported()) {
                Desktop.getDesktop().browse(new URI(shortUrl.getOriginalUrl()));
            }
        } catch (Exception e) {
            System.err.println("Failed to open browser: " + e.getMessage());
        }

        String message = String.format("Redirecting... Remaining clicks: %d",
                shortUrl.getRemainingClicks());
        return new RedirectResult(true, message, shortUrl.getOriginalUrl());
    }

    /**
     * Получить все ссылки пользователя
     */
    public List<ShortUrl> getUserUrls(UUID userId) {
        return repository.findByUserId(userId);
    }

    /**
     * Удалить ссылку (только владелец)
     */
    public boolean deleteUrl(String shortCode, UUID userId) {
        Optional<ShortUrl> urlOpt = repository.findByShortCode(shortCode);

        if (urlOpt.isEmpty()) {
            return false;
        }

        ShortUrl shortUrl = urlOpt.get();
        if (!shortUrl.canAccess(userId)) {
            throw new SecurityException("Access denied. You can only delete your own links");
        }

        repository.delete(shortCode);
        return true;
    }

    /**
     * Обновить лимит кликов (только владелец)
     */
    public boolean updateClickLimit(String shortCode, UUID userId, int newLimit) {
        if (newLimit < 0) {
            throw new IllegalArgumentException("Click limit must be non-negative");
        }

        Optional<ShortUrl> urlOpt = repository.findByShortCode(shortCode);

        if (urlOpt.isEmpty()) {
            return false;
        }

        ShortUrl shortUrl = urlOpt.get();
        if (!shortUrl.canAccess(userId)) {
            throw new SecurityException("Access denied. You can only edit your own links");
        }

        shortUrl.setClickLimit(newLimit);
        return true;
    }

    /**
     * Получить информацию о ссылке
     */
    public Optional<ShortUrl> getUrlInfo(String shortCode) {
        return repository.findByShortCode(shortCode);
    }

    /**
     * Автоматическая очистка устаревших ссылок
     */
    private void startCleanupScheduler() {
        long interval = config.getCleanupIntervalSeconds();
        cleanupScheduler.scheduleAtFixedRate(
                this::cleanupExpiredUrls,
                interval,
                interval,
                TimeUnit.SECONDS
        );
    }

    private void cleanupExpiredUrls() {
        List<ShortUrl> expired = repository.findExpired();
        for (ShortUrl url : expired) {
            repository.delete(url.getShortCode());
            System.out.println("Auto-deleted expired link: " + url.getShortCode());
        }
    }

    public void shutdown() {
        cleanupScheduler.shutdown();
    }

    public String getFullShortUrl(String shortCode) {
        return config.getBaseDomain() + "/" + shortCode;
    }

    /**
     * Результат редиректа
     */
    public static class RedirectResult {
        private final boolean success;
        private final String message;
        private final String originalUrl;

        public RedirectResult(boolean success, String message, String originalUrl) {
            this.success = success;
            this.message = message;
            this.originalUrl = originalUrl;
        }

        public boolean isSuccess() {
            return success;
        }

        public String getMessage() {
            return message;
        }

        public String getOriginalUrl() {
            return originalUrl;
        }
    }
}
package main.java.com.urlshortener.model;

import java.time.LocalDateTime;
import java.util.UUID;

public class ShortUrl {
    private final String shortCode;
    private final String originalUrl;
    private final UUID userId;
    private final LocalDateTime createdAt;
    private final LocalDateTime expiresAt;
    private int clickLimit;
    private int clickCount;
    private boolean isActive;

    public ShortUrl(String shortCode, String originalUrl, UUID userId,
                    LocalDateTime createdAt, LocalDateTime expiresAt, int clickLimit) {
        this.shortCode = shortCode;
        this.originalUrl = originalUrl;
        this.userId = userId;
        this.createdAt = createdAt;
        this.expiresAt = expiresAt;
        this.clickLimit = clickLimit;
        this.clickCount = 0;
        this.isActive = true;
    }

    public boolean incrementClick() {
        if (!isActive) {
            return false;
        }
        clickCount++;
        if (clickCount >= clickLimit) {
            isActive = false;
        }
        return true;
    }

    public boolean isExpired() {
        return LocalDateTime.now().isAfter(expiresAt);
    }

    public boolean canAccess(UUID requestUserId) {
        return userId.equals(requestUserId);
    }

    // Getters
    public String getShortCode() {
        return shortCode;
    }

    public String getOriginalUrl() {
        return originalUrl;
    }

    public UUID getUserId() {
        return userId;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public LocalDateTime getExpiresAt() {
        return expiresAt;
    }

    public int getClickLimit() {
        return clickLimit;
    }

    public int getClickCount() {
        return clickCount;
    }

    public boolean isActive() {
        return isActive;
    }

    public void setActive(boolean active) {
        isActive = active;
    }

    public void setClickLimit(int newLimit) {
        this.clickLimit = newLimit;
        this.clickCount = Math.min(this.clickCount, newLimit);
        this.isActive = this.clickCount < newLimit;
    }

    public int getRemainingClicks() {
        return Math.max(0, clickLimit - clickCount);
    }
}
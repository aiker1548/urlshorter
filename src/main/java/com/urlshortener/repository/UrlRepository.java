package main.java.com.urlshortener.repository;

import main.java.com.urlshortener.model.ShortUrl;

import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

public class UrlRepository {
    private final Map<String, ShortUrl> urlsByShortCode;
    private final Map<UUID, List<String>> urlsByUser;

    public UrlRepository() {
        this.urlsByShortCode = new ConcurrentHashMap<>();
        this.urlsByUser = new ConcurrentHashMap<>();
    }

    public void save(ShortUrl shortUrl) {
        urlsByShortCode.put(shortUrl.getShortCode(), shortUrl);

        urlsByUser.computeIfAbsent(shortUrl.getUserId(), k -> new ArrayList<>())
                .add(shortUrl.getShortCode());
    }

    public Optional<ShortUrl> findByShortCode(String shortCode) {
        return Optional.ofNullable(urlsByShortCode.get(shortCode));
    }

    public List<ShortUrl> findByUserId(UUID userId) {
        List<String> shortCodes = urlsByUser.getOrDefault(userId, Collections.emptyList());
        return shortCodes.stream()
                .map(urlsByShortCode::get)
                .filter(Objects::nonNull)
                .collect(Collectors.toList());
    }

    public void delete(String shortCode) {
        ShortUrl removed = urlsByShortCode.remove(shortCode);
        if (removed != null) {
            List<String> userUrls = urlsByUser.get(removed.getUserId());
            if (userUrls != null) {
                userUrls.remove(shortCode);
            }
        }
    }

    public List<ShortUrl> findExpired() {
        LocalDateTime now = LocalDateTime.now();
        return urlsByShortCode.values().stream()
                .filter(url -> url.getExpiresAt().isBefore(now))
                .collect(Collectors.toList());
    }

    public int count() {
        return urlsByShortCode.size();
    }

    public List<ShortUrl> findAll() {
        return new ArrayList<>(urlsByShortCode.values());
    }
}
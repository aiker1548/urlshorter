package main.java.com.urlshortener.util;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Base64;
import java.util.UUID;

public class UrlShortener {
    private static final String BASE62_CHARS = "0123456789ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz";

    /**
     * Генерирует уникальный короткий код для URL и пользователя
     * Разные пользователи получат разные коды для одного URL
     */
    public static String generateShortCode(String originalUrl, UUID userId, int length) {
        try {
            // Комбинируем URL и userId для уникальности
            String combined = originalUrl + userId.toString();

            // Генерируем хеш
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(combined.getBytes(StandardCharsets.UTF_8));

            // Конвертируем в Base62
            return toBase62(hash, length);
        } catch (NoSuchAlgorithmException e) {
            throw new RuntimeException("SHA-256 algorithm not available", e);
        }
    }

    private static String toBase62(byte[] hash, int length) {
        // Конвертируем байты в положительное число
        long num = 0;
        for (int i = 0; i < Math.min(hash.length, 8); i++) {
            num = (num << 8) | (hash[i] & 0xFF);
        }

        // Берем абсолютное значение
        num = Math.abs(num);

        StringBuilder result = new StringBuilder();
        while (result.length() < length) {
            result.append(BASE62_CHARS.charAt((int) (num % 62)));
            num /= 62;
        }

        return result.toString();
    }

    /**
     * Валидация URL
     */
    public static boolean isValidUrl(String url) {
        if (url == null || url.trim().isEmpty()) {
            return false;
        }

        String urlLower = url.toLowerCase();
        return urlLower.startsWith("http://") || urlLower.startsWith("https://");
    }
}
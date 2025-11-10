package main.java.com.urlshortener.config;

import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;

public class AppConfig {
    private static AppConfig instance;
    private final Properties properties;

    private AppConfig() {
        properties = new Properties();
        try (InputStream input = new FileInputStream("src/main/resources/application.properties")) {
            if (input == null) {
                throw new RuntimeException("Unable to find application.properties");
            }
            properties.load(input);
        } catch (IOException e) {
            throw new RuntimeException("Failed to load configuration", e);
        }
    }

    public static AppConfig getInstance() {
        if (instance == null) {
            instance = new AppConfig();
        }
        return instance;
    }

    public int getLinkTtlSeconds() {
        return Integer.parseInt(properties.getProperty("link.ttl.seconds", "86400"));
    }

    public int getDefaultClickLimit() {
        return Integer.parseInt(properties.getProperty("link.default.click.limit", "10"));
    }

    public int getShortUrlLength() {
        return Integer.parseInt(properties.getProperty("short.url.length", "6"));
    }

    public String getBaseDomain() {
        return properties.getProperty("base.domain", "clck.ru");
    }

    public int getCleanupIntervalSeconds() {
        return Integer.parseInt(properties.getProperty("cleanup.interval.seconds", "60"));
    }
}
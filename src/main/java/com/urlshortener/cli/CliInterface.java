package main.java.com.urlshortener.cli;

import main.java.com.urlshortener.model.ShortUrl;
import main.java.com.urlshortener.service.UrlService;

import java.io.*;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Scanner;
import java.util.UUID;

public class CliInterface {
    private final UrlService urlService;
    private UUID currentUserId;
    private final Scanner scanner;
    private static final String USER_ID_FILE = "user_id.txt";
    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    public CliInterface(UrlService urlService) {
        this.urlService = urlService;
        this.scanner = new Scanner(System.in);
        this.currentUserId = loadOrCreateUserId();
    }

    private UUID loadOrCreateUserId() {
        File file = new File(USER_ID_FILE);

        if (file.exists()) {
            try (BufferedReader reader = new BufferedReader(new FileReader(file))) {
                String savedId = reader.readLine();
                System.out.println("Welcome back! Your user ID: " + savedId);
                return UUID.fromString(savedId);
            } catch (IOException e) {
                System.out.println("Failed to load user ID, creating new one");
            }
        }

        UUID newId = UUID.randomUUID();
        try (BufferedWriter writer = new BufferedWriter(new FileWriter(file))) {
            writer.write(newId.toString());
            System.out.println("New user created! Your ID: " + newId);
        } catch (IOException e) {
            System.err.println("Failed to save user ID: " + e.getMessage());
        }

        return newId;
    }

    public void start() {
        System.out.println("\n=== URL Shortener Service ===");
        System.out.println("Type 'help' for available commands\n");

        while (true) {
            System.out.print("> ");
            String input = scanner.nextLine().trim();

            if (input.isEmpty()) {
                continue;
            }

            try {
                if (!handleCommand(input)) {
                    break;
                }
            } catch (Exception e) {
                System.err.println("Error: " + e.getMessage());
            }
        }

        scanner.close();
        urlService.shutdown();
    }

    private boolean handleCommand(String input) {
        String[] parts = input.split("\\s+", 2);
        String command = parts[0].toLowerCase();

        switch (command) {
            case "help":
                showHelp();
                break;
            case "create":
                handleCreate(parts);
                break;
            case "open":
            case "redirect":
                handleOpen(parts);
                break;
            case "list":
                handleList();
                break;
            case "info":
                handleInfo(parts);
                break;
            case "delete":
                handleDelete(parts);
                break;
            case "update-limit":
                handleUpdateLimit(parts);
                break;
            case "myid":
                System.out.println("Your User ID: " + currentUserId);
                break;
            case "exit":
            case "quit":
                System.out.println("Goodbye!");
                return false;
            default:
                System.out.println("Unknown command. Type 'help' for available commands");
        }

        return true;
    }

    private void showHelp() {
        System.out.println("\nAvailable commands:");
        System.out.println("  create <URL> [click_limit]  - Create a short URL");
        System.out.println("                                Example: create https://google.com 5");
        System.out.println("  open <short_code>           - Open URL in browser");
        System.out.println("  list                        - List all your URLs");
        System.out.println("  info <short_code>           - Show URL details");
        System.out.println("  delete <short_code>         - Delete a URL");
        System.out.println("  update-limit <short_code> <new_limit> - Update click limit");
        System.out.println("  myid                        - Show your user ID");
        System.out.println("  help                        - Show this help");
        System.out.println("  exit                        - Exit the program\n");
    }

    private void handleCreate(String[] parts) {
        if (parts.length < 2) {
            System.out.println("Usage: create <URL> [click_limit]");
            System.out.println("Example: create https://google.com 5");
            return;
        }

        String[] args = parts[1].split("\\s+");
        String url = args[0];
        Integer clickLimit = null;

        if (args.length > 1) {
            try {
                clickLimit = Integer.parseInt(args[1]);
                if (clickLimit < 1) {
                    System.out.println("Click limit must be positive");
                    return;
                }
            } catch (NumberFormatException e) {
                System.out.println("Invalid click limit. Must be a number");
                return;
            }
        }

        ShortUrl shortUrl = urlService.createShortUrl(url, currentUserId, clickLimit);
        String fullUrl = urlService.getFullShortUrl(shortUrl.getShortCode());

        System.out.println("\n✓ Short URL created successfully!");
        System.out.println("  Short URL: " + fullUrl);
        System.out.println("  Original:  " + shortUrl.getOriginalUrl());
        System.out.println("  Click limit: " + shortUrl.getClickLimit());
        System.out.println("  Expires at: " + shortUrl.getExpiresAt().format(DATE_FORMATTER));
        System.out.println("  Short code: " + shortUrl.getShortCode());
        System.out.println();
    }

    private void handleOpen(String[] parts) {
        if (parts.length < 2) {
            System.out.println("Usage: open <short_code>");
            return;
        }

        String shortCode = parts[1].trim();
        UrlService.RedirectResult result = urlService.redirect(shortCode);

        if (result.isSuccess()) {
            System.out.println("✓ " + result.getMessage());
            System.out.println("  Opening: " + result.getOriginalUrl());
        } else {
            System.out.println("✗ " + result.getMessage());
        }
    }

    private void handleList() {
        List<ShortUrl> urls = urlService.getUserUrls(currentUserId);

        if (urls.isEmpty()) {
            System.out.println("You don't have any short URLs yet");
            return;
        }

        System.out.println("\nYour short URLs:");
        System.out.println("─".repeat(100));

        for (ShortUrl url : urls) {
            String status = url.isActive() && !url.isExpired() ? "✓ Active" : "✗ Inactive";
            String fullUrl = urlService.getFullShortUrl(url.getShortCode());

            System.out.printf("%-20s %s%n", fullUrl, status);
            System.out.printf("  Original: %s%n", url.getOriginalUrl());
            System.out.printf("  Clicks: %d/%d  |  Expires: %s%n",
                    url.getClickCount(),
                    url.getClickLimit(),
                    url.getExpiresAt().format(DATE_FORMATTER)
            );
            System.out.println();
        }
    }

    private void handleInfo(String[] parts) {
        if (parts.length < 2) {
            System.out.println("Usage: info <short_code>");
            return;
        }

        String shortCode = parts[1].trim();
        var urlOpt = urlService.getUrlInfo(shortCode);

        if (urlOpt.isEmpty()) {
            System.out.println("Short URL not found");
            return;
        }

        ShortUrl url = urlOpt.get();
        String fullUrl = urlService.getFullShortUrl(url.getShortCode());

        System.out.println("\nURL Information:");
        System.out.println("  Short URL: " + fullUrl);
        System.out.println("  Original:  " + url.getOriginalUrl());
        System.out.println("  Status:    " + (url.isActive() && !url.isExpired() ? "Active" : "Inactive"));
        System.out.println("  Clicks:    " + url.getClickCount() + "/" + url.getClickLimit());
        System.out.println("  Remaining: " + url.getRemainingClicks());
        System.out.println("  Created:   " + url.getCreatedAt().format(DATE_FORMATTER));
        System.out.println("  Expires:   " + url.getExpiresAt().format(DATE_FORMATTER));
        System.out.println("  Owner:     " + (url.getUserId().equals(currentUserId) ? "You" : "Another user"));
        System.out.println();
    }

    private void handleDelete(String[] parts) {
        if (parts.length < 2) {
            System.out.println("Usage: delete <short_code>");
            return;
        }

        String shortCode = parts[1].trim();

        try {
            if (urlService.deleteUrl(shortCode, currentUserId)) {
                System.out.println("✓ Short URL deleted successfully");
            } else {
                System.out.println("✗ Short URL not found");
            }
        } catch (SecurityException e) {
            System.out.println("✗ " + e.getMessage());
        }
    }

    private void handleUpdateLimit(String[] parts) {
        if (parts.length < 2) {
            System.out.println("Usage: update-limit <short_code> <new_limit>");
            return;
        }

        String[] args = parts[1].split("\\s+");
        if (args.length < 2) {
            System.out.println("Usage: update-limit <short_code> <new_limit>");
            return;
        }

        String shortCode = args[0];
        try {
            int newLimit = Integer.parseInt(args[1]);

            if (urlService.updateClickLimit(shortCode, currentUserId, newLimit)) {
                System.out.println("✓ Click limit updated successfully");
            } else {
                System.out.println("✗ Short URL not found");
            }
        } catch (NumberFormatException e) {
            System.out.println("✗ Invalid limit. Must be a number");
        } catch (SecurityException e) {
            System.out.println("✗ " + e.getMessage());
        }
    }
}
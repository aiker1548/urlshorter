package main.java.com.urlshortener;

import main.java.com.urlshortener.cli.CliInterface;
import main.java.com.urlshortener.service.UrlService;

public class Main {
    public static void main(String[] args) {
        UrlService urlService = new UrlService();
        CliInterface cli = new CliInterface(urlService);
        cli.start();
    }
}
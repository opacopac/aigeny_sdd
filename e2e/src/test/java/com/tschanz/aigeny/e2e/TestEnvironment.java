package com.tschanz.aigeny.e2e;

import com.microsoft.playwright.Browser;
import com.microsoft.playwright.Playwright;
import com.tschanz.aigeny.AigenyApplication;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.web.servlet.context.ServletWebServerApplicationContext;
import org.springframework.context.ConfigurableApplicationContext;

/** Starts the application on a random port and one headless Chromium, once per test JVM. */
final class TestEnvironment {

    private static TestEnvironment instance;

    private final ConfigurableApplicationContext app;
    private final Playwright playwright;
    private final Browser browser;
    private final String baseUrl;

    private TestEnvironment() {
        app = SpringApplication.run(AigenyApplication.class, "--server.port=0");
        int port = ((ServletWebServerApplicationContext) app).getWebServer().getPort();
        baseUrl = "http://localhost:" + port;
        playwright = Playwright.create();
        browser = playwright.chromium().launch();
        Runtime.getRuntime().addShutdownHook(new Thread(this::close));
    }

    static synchronized TestEnvironment get() {
        if (instance == null) {
            instance = new TestEnvironment();
        }
        return instance;
    }

    Browser browser() {
        return browser;
    }

    String baseUrl() {
        return baseUrl;
    }

    private void close() {
        browser.close();
        playwright.close();
        app.close();
    }
}

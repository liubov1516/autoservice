package com.example.autoservice.integration.http;

import com.example.autoservice.integration.config.NotificationClientProperties;
import com.example.autoservice.integration.error.NotificationServiceUnavailableException;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

// Справжні сокети: перевіряємо, що тайм-аути з конфігурації справді працюють,
// а відмова з'єднання й повільна відповідь дають "недоступно".
class HttpTimeoutsTest {

    private HttpServer server;

    @AfterEach
    void tearDown() {
        if (server != null) {
            server.stop(0);
        }
    }

    @Test
    void slowServerExceedsReadTimeoutAndBecomesUnavailable() throws Exception {
        server = HttpServer.create(new InetSocketAddress("localhost", 0), 0);
        server.createContext("/", exchange -> {
            try {
                Thread.sleep(1500); // набагато довше за readTimeout
            } catch (InterruptedException ignored) {
                Thread.currentThread().interrupt();
            }
            exchange.sendResponseHeaders(200, -1);
            exchange.close();
        });
        server.start();
        HttpNotificationAdapter adapter = adapterFor("http://localhost:" + server.getAddress().getPort(),
                Duration.ofMillis(500), Duration.ofMillis(200));

        long started = System.nanoTime();
        assertThatThrownBy(() -> adapter.countForOrder(5))
                .isInstanceOf(NotificationServiceUnavailableException.class);
        long elapsedMs = (System.nanoTime() - started) / 1_000_000;

        // відповіді чекали приблизно readTimeout, а не 1.5 секунди
        assertThat(elapsedMs).isLessThan(1200);
    }

    @Test
    void connectionRefusedBecomesUnavailable() throws Exception {
        int freePort;
        try (ServerSocket socket = new ServerSocket(0)) {
            freePort = socket.getLocalPort();
        } // порт закрито - нікого немає
        HttpNotificationAdapter adapter = adapterFor("http://localhost:" + freePort,
                Duration.ofMillis(500), Duration.ofMillis(500));

        assertThatThrownBy(() -> adapter.latestForOrder(5))
                .isInstanceOf(NotificationServiceUnavailableException.class);
    }

    private static HttpNotificationAdapter adapterFor(String baseUrl, Duration connect, Duration read) {
        NotificationClientProperties.Http http = new NotificationClientProperties.Http();
        http.setBaseUrl(baseUrl);
        http.setConnectTimeout(connect);
        http.setReadTimeout(read);
        return new HttpNotificationAdapter(NotificationHttpClientFactory.create(http));
    }
}

package ru.perfdemo.close;

import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.web.client.RestClient;
import ru.perfdemo.registry.OwnerRegistryClient;

import java.io.IOException;
import java.math.BigDecimal;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.concurrent.Executors;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Проверяет отправку уведомления на настоящий HTTP-сервер.
 */
class OwnerRegistryClientTest {

    private static final OwnerRegistryClient.RepairClosedNotice NOTICE = new OwnerRegistryClient.RepairClosedNotice(
            "A1", "50001999", "7700007919", LocalDate.of(2026, 12, 1), new BigDecimal("100.00"));

    private HttpServer server;
    private volatile long delayMillis;
    private volatile String receivedBody;

    @BeforeEach
    void startServer() throws IOException {
        server = HttpServer.create(new InetSocketAddress("localhost", 0), 0);
        server.setExecutor(Executors.newCachedThreadPool());
        server.createContext("/api/repairs/closed", exchange -> {
            try {
                receivedBody = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
                Thread.sleep(delayMillis);
                exchange.sendResponseHeaders(200, -1);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            } finally {
                exchange.close();
            }
        });
        server.start();
    }

    @AfterEach
    void stopServer() {
        server.stop(0);
    }

    @Test
    void fastRegistryAcceptsNotice() {
        delayMillis = 0;

        client().repairClosed(NOTICE);

        assertThat(receivedBody).contains("\"actNumber\":\"A1\"").contains("\"ownerInn\":\"7700007919\"");
    }

    private OwnerRegistryClient client() {
        return new OwnerRegistryClient(RestClient.builder(),
                "http://localhost:" + server.getAddress().getPort());
    }
}

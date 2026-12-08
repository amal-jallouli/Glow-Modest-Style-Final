package tn.iit.glow.assistant.gemini;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.Test;

import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;

class GeminiStreamingTimeoutTest {

    @Test
    void streamingMustStopWhenDeadlineExpires() throws Exception {

        CountDownLatch release = new CountDownLatch(1);

        HttpServer server = HttpServer.create(
            new InetSocketAddress("127.0.0.1", 0), 0
        );

        server.createContext("/", exchange -> {
            try {
                exchange.getRequestBody().readAllBytes();

                exchange.getResponseHeaders().add(
                    "Content-Type", "text/event-stream"
                );

                exchange.sendResponseHeaders(200, 0);

                var output = exchange.getResponseBody();

                output.write(
                    "data: {}\n\n".getBytes(StandardCharsets.UTF_8)
                );

                output.flush();

                release.await(15, TimeUnit.SECONDS);

            } catch (InterruptedException ex) {
                Thread.currentThread().interrupt();
            } finally {
                exchange.close();
            }
        });

        server.start();

        try {
            GeminiClient client = new GeminiClient(
                new ObjectMapper(),
                "http://127.0.0.1:" + server.getAddress().getPort(),
                "fake-test-api-key",
                "test-model",
                Duration.ofSeconds(2),
                0.2,
                128
            );

            assertTimeoutPreemptively(Duration.ofSeconds(8), () -> {

                GeminiClient.GeminiException error = assertThrows(
                    GeminiClient.GeminiException.class,
                    () -> client.stream(
                        "Test",
                        List.of(new GeminiClient.Turn("user", "Bonjour")),
                        text -> {},
                        () -> false
                    )
                );

                assertEquals(504, error.status());
            });

        } finally {
            release.countDown();
            server.stop(0);
        }
    }
}

package de.rwth.matchday.llm.adapter.out.llm;

import de.rwth.matchday.llm.application.exception.ExternalServiceUnavailableException;
import de.rwth.matchday.llm.domain.model.exception.InvalidModelAnswerException;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Against a tiny local OpenAI compatible server - no key and no network needed.
 */
class KiConnectChatAdapterTest {
    private HttpServer server;
    private final AtomicReference<String> authorization = new AtomicReference<>();
    private final AtomicReference<String> requestBody = new AtomicReference<>();

    private String start(int status, String answer) throws Exception {
        server = HttpServer.create(new InetSocketAddress("localhost", 0), 0);
        server.createContext("/api/v1/chat/completions", exchange -> {
            authorization.set(exchange.getRequestHeaders().getFirst("Authorization"));
            requestBody.set(new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
            byte[] body = answer.getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(status, body.length);
            exchange.getResponseBody().write(body);
            exchange.close();
        });
        server.start();
        return "http://localhost:" + server.getAddress().getPort() + "/api/v1";
    }

    @AfterEach
    void stop() {
        if (server != null) {
            server.stop(0);
        }
    }

    @Test
    void sendsChatCompletionWithKeyAndModel() throws Exception {
        String url = start(200, "{\"choices\":[{\"message\":{\"role\":\"assistant\",\"content\":\"Hallo\"}}]}");
        KiConnectChatAdapter adapter = new KiConnectChatAdapter(url, "test-key", "test-model", Duration.ofSeconds(2));

        assertThat(adapter.complete("system", "user")).isEqualTo("Hallo");
        assertThat(authorization.get()).isEqualTo("Bearer test-key");
        assertThat(requestBody.get()).contains("\"model\":\"test-model\"", "\"role\":\"system\"", "\"content\":\"user\"");
    }

    @Test
    void errorsAreTranslated() throws Exception {
        String url = start(401, "{\"error\":\"invalid key\"}");
        KiConnectChatAdapter adapter = new KiConnectChatAdapter(url, "wrong", "test-model", Duration.ofSeconds(2));
        assertThatThrownBy(() -> adapter.complete("s", "u")).isInstanceOf(ExternalServiceUnavailableException.class);

        stop();
        String emptyUrl = start(200, "{\"choices\":[]}");
        KiConnectChatAdapter emptyAdapter = new KiConnectChatAdapter(emptyUrl, "key", "test-model", Duration.ofSeconds(2));
        assertThatThrownBy(() -> emptyAdapter.complete("s", "u")).isInstanceOf(InvalidModelAnswerException.class);

        assertThatThrownBy(() -> new KiConnectChatAdapter(url, "", "m", Duration.ofSeconds(2))).isInstanceOf(IllegalStateException.class);
    }
}

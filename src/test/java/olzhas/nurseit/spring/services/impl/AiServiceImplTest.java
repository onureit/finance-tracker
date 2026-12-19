package olzhas.nurseit.spring.services.impl;

import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.net.InetAddress;
import java.net.InetSocketAddress;

import static org.assertj.core.api.Assertions.assertThat;

class AiServiceImplTest {

    private static final String UNAVAILABLE = "Could not generate insights at this time.";

    @Test
    void hidesGeminiErrorDetailsFromTheUser() throws Exception {
        assertThat(insightsWhenGeminiReturns(403)).isEqualTo(UNAVAILABLE);
    }

    @Test
    void tellsTheUserToWaitWhenRateLimited() throws Exception {
        assertThat(insightsWhenGeminiReturns(429)).contains("Rate limit exceeded");
    }

    @Test
    void hidesConnectionErrorsFromTheUser() {
        assertThat(insightsFrom("http://127.0.0.1:1/")).isEqualTo(UNAVAILABLE);
    }

    @Test
    void removesMarkdownBoldMarkers() throws Exception {
        String reply = "{\"candidates\":[{\"content\":{\"parts\":[{\"text\":\"1. **Save more:** cut taxis\"}]}}]}";

        assertThat(insightsWhenGeminiReturns(200, reply)).isEqualTo("1. Save more: cut taxis");
    }

    private String insightsWhenGeminiReturns(int status) throws Exception {
        return insightsWhenGeminiReturns(status, "{\"error\":\"details\"}");
    }

    private String insightsWhenGeminiReturns(int status, String reply) throws Exception {
        HttpServer gemini = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        gemini.createContext("/", exchange -> {
            byte[] body = reply.getBytes();
            exchange.getResponseHeaders().set("Content-Type", "application/json");
            exchange.sendResponseHeaders(status, body.length);
            exchange.getResponseBody().write(body);
            exchange.close();
        });
        gemini.start();
        try {
            return insightsFrom("http://127.0.0.1:" + gemini.getAddress().getPort() + "/");
        } finally {
            gemini.stop(0);
        }
    }

    private String insightsFrom(String url) {
        AiServiceImpl service = new AiServiceImpl();
        ReflectionTestUtils.setField(service, "apiUrl", url);
        ReflectionTestUtils.setField(service, "apiKey", "test-key");
        return service.getInsights("prompt");
    }
}

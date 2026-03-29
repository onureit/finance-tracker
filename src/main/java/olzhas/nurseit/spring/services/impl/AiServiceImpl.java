package olzhas.nurseit.spring.services.impl;

import olzhas.nurseit.spring.services.AiService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

import java.util.List;
import java.util.Map;

@Service
public class AiServiceImpl implements AiService {

    @Value("${gemini.api.key}")
    private String apiKey;

    @Value("${gemini.api.url}")
    private String apiUrl;

    private final WebClient webClient;


    public AiServiceImpl() {
        this.webClient = WebClient.builder().build();
    }

    public String getInsights(String prompt) {
        Map<String, Object> requestBody = Map.of(
                "contents", List.of(
                        Map.of("parts", List.of(
                                Map.of("text", prompt)
                        ))
                )
        );

        try {
            Map response = webClient.post()
                    .uri(apiUrl + "?key=" + apiKey)
                    .header("Content-Type", "application/json")
                    .bodyValue(requestBody)
                    .retrieve()
                    .onStatus(status -> status.value() == 429, res ->
                            Mono.error(new RuntimeException("Rate limit exceeded — please wait a moment")))
                    .onStatus(status -> status.is4xxClientError() || status.is5xxServerError(), res ->
                            res.bodyToMono(String.class).flatMap(body -> {
                                System.out.println("Gemini error response: " + body); // ← prints real error
                                return Mono.error(new RuntimeException("Gemini error: " + body));
                            }))
                    .bodyToMono(Map.class)
                    .block();

            return extractText(response);

        } catch (RuntimeException e) {
            System.out.println("Exception: " + e.getMessage());
            return "⚠ " + e.getMessage();
        }
    }

    private String extractText(Map response) {
        try {
            List candidates = (List) response.get("candidates");
            Map first = (Map) candidates.get(0);
            Map content = (Map) first.get("content");
            List parts = (List) content.get("parts");
            Map part = (Map) parts.get(0);
            return (String) part.get("text");
        } catch (Exception e) {
            return "Could not generate insights at this time.";
        }
    }
}
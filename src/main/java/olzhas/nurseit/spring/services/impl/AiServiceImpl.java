package olzhas.nurseit.spring.services.impl;

import olzhas.nurseit.spring.services.AiService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClientResponseException;

import java.util.List;
import java.util.Map;

@Service
public class AiServiceImpl implements AiService {

    private static final String UNAVAILABLE = "Could not generate insights at this time.";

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
                    .bodyToMono(Map.class)
                    .block();

            return extractText(response);

        } catch (WebClientResponseException.TooManyRequests e) {
            return "⚠ Rate limit exceeded — please wait a moment";
        } catch (WebClientResponseException e) {
            System.out.println("Gemini error response: " + e.getResponseBodyAsString());
            return UNAVAILABLE;
        } catch (RuntimeException e) {
            System.out.println("Exception: " + e.getMessage());
            return UNAVAILABLE;
        }
    }

    private String extractText(Map response) {
        try {
            List candidates = (List) response.get("candidates");
            Map first = (Map) candidates.get(0);
            Map content = (Map) first.get("content");
            List parts = (List) content.get("parts");
            Map part = (Map) parts.get(0);
            return ((String) part.get("text")).replace("**", ""); // the page shows plain text, not Markdown
        } catch (Exception e) {
            return UNAVAILABLE;
        }
    }
}
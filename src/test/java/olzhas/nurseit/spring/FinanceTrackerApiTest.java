package olzhas.nurseit.spring;

import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

// Runs the whole app over HTTP on an in-memory database, so PostgreSQL is not needed.
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
        "spring.datasource.url=jdbc:h2:mem:finance;MODE=PostgreSQL",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.jpa.properties.hibernate.dialect=org.hibernate.dialect.H2Dialect",
        "spring.jpa.show-sql=false",
        "jwt.secret=test-secret-that-is-at-least-32-bytes-long",
        "gemini.api.key=test-key"
})
class FinanceTrackerApiTest {

    @Autowired
    private TestRestTemplate http;

    @Test
    void servesThePageWithoutLogin() {
        ResponseEntity<String> page = http.getForEntity("/", String.class);

        assertThat(page.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(page.getBody()).contains("<title>Finance Tracker</title>");
    }

    @Test
    void transactionsDoNotExposeTheAccount() {
        JsonNode transaction = addAndFetchTransaction();

        assertThat(transaction.get("description").asText()).isEqualTo("Salary");
        assertThat(transaction.has("account")).isFalse();
    }

    @Test
    void newTransactionsAreDated() {
        JsonNode createdAt = addAndFetchTransaction().get("createdAt");

        assertThat(createdAt.isNull()).as("createdAt is null").isFalse();
        assertThat(LocalDateTime.parse(createdAt.asText()).toLocalDate())
                .isBetween(LocalDate.now().minusDays(1), LocalDate.now());
    }

    private JsonNode addAndFetchTransaction() {
        JsonNode login = http.postForObject("/auth/register",
                Map.of("username", "user-" + UUID.randomUUID(), "password", "secret123"), JsonNode.class);
        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(login.get("token").asText());

        http.exchange("/me/transactions", HttpMethod.POST, new HttpEntity<>(
                Map.of("amount", 1000, "type", "INCOME", "description", "Salary"), headers), Void.class);
        return http.exchange("/me/transactions", HttpMethod.GET, new HttpEntity<>(headers), JsonNode.class)
                .getBody().get(0);
    }
}

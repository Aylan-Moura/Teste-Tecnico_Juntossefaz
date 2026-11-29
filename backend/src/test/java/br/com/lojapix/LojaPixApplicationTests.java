package br.com.lojapix;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Import;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
    "gateway.base-url=https://sandbox.invalid/api",
    "gateway.token=test-token",
    "spring.autoconfigure.exclude=org.springframework.boot.jdbc.autoconfigure.DataSourceAutoConfiguration"
})
@Import(LojaPixApplicationTests.TestController.class)
class LojaPixApplicationTests {
    @LocalServerPort
    private int port;

    @Test
    void exposesHealthWithARequestId() throws Exception {
        var response = get("/actuator/health");

        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(response.body()).contains("\"status\":\"UP\"");
        assertThat(requestId(response)).matches("[0-9a-f-]{36}");
        assertThat(requestId(get("/actuator/health"))).isNotEqualTo(requestId(response));
    }

    @Test
    void leavesOtherActuatorEndpointsUnexposed() throws Exception {
        assertThat(get("/actuator/env").statusCode()).isEqualTo(404);
    }

    @Test
    void returnsProblemDetailWithRequestIdForAnUnknownRoute() throws Exception {
        var response = get("/missing");

        assertThat(response.statusCode()).isEqualTo(404);
        assertThat(response.headers().firstValue("Content-Type").orElseThrow())
            .startsWith("application/problem+json");
        assertThat(response.body()).contains(requestId(response));
    }

    @Test
    void omitsInternalExceptionMessagesFromTheResponse() throws Exception {
        var response = get("/test-failure");

        assertThat(response.statusCode()).isEqualTo(500);
        assertThat(response.headers().firstValue("Content-Type").orElseThrow())
            .startsWith("application/problem+json");
        assertThat(response.body()).contains(requestId(response)).doesNotContain("internal-test-detail");
    }

    private HttpResponse<String> get(String path) throws Exception {
        try (var client = HttpClient.newHttpClient()) {
            var request = HttpRequest.newBuilder(URI.create("http://localhost:" + port + path)).build();
            return client.send(request, HttpResponse.BodyHandlers.ofString());
        }
    }

    private String requestId(HttpResponse<String> response) {
        return response.headers().firstValue("X-Request-Id").orElseThrow();
    }

    @RestController
    static class TestController {
        @GetMapping("/test-failure")
        void fail() {
            throw new IllegalStateException("internal-test-detail");
        }
    }
}

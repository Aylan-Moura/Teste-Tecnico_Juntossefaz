package br.com.lojapix;

import static org.assertj.core.api.Assertions.assertThat;

import br.com.lojapix.config.SecurityConfiguration;
import br.com.lojapix.gateway.GatewayException;
import br.com.lojapix.shared.ApiExceptionHandler;
import br.com.lojapix.shared.RequestIdFilter;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.security.autoconfigure.UserDetailsServiceAutoConfiguration;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Profile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

@SpringBootTest(classes = LojaPixApplicationTests.WebTestConfiguration.class,
    webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
    "spring.autoconfigure.exclude=org.springframework.boot.jdbc.autoconfigure.DataSourceAutoConfiguration"
})
@ActiveProfiles("web-infrastructure-test")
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

    @ParameterizedTest
    @CsvSource({"AUTHENTICATION, 502", "REJECTED, 502", "RATE_LIMITED, 503", "UNAVAILABLE, 503", "TIMEOUT, 504"})
    void translatesGatewayFailuresToProblemDetail(String reason, int status) throws Exception {
        var response = get("/test-gateway-failure/" + reason);

        assertThat(response.statusCode()).isEqualTo(status);
        assertThat(response.headers().firstValue("Content-Type").orElseThrow())
            .startsWith("application/problem+json");
        assertThat(response.body()).contains("Falha ao processar o pagamento no gateway.", requestId(response));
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

    @Configuration(proxyBeanMethods = false)
    @EnableAutoConfiguration(exclude = UserDetailsServiceAutoConfiguration.class)
    @Profile("web-infrastructure-test")
    @Import({SecurityConfiguration.class, TestController.class, ApiExceptionHandler.class, RequestIdFilter.class})
    static class WebTestConfiguration {
    }

    @RestController
    static class TestController {
        @GetMapping("/test-gateway-failure/{reason}")
        void gatewayFail(@PathVariable GatewayException.Reason reason) {
            throw new GatewayException(reason);
        }

        @GetMapping("/test-failure")
        void fail() {
            throw new IllegalStateException("internal-test-detail");
        }
    }
}

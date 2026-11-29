package br.com.lojapix;

import static org.assertj.core.api.Assertions.assertThat;

import br.com.lojapix.config.OpenApiConfiguration;
import br.com.lojapix.config.SecurityConfiguration;
import br.com.lojapix.gateway.GatewayException;
import br.com.lojapix.shared.ApiExceptionHandler;
import br.com.lojapix.shared.RequestIdFilter;
import java.net.CookieManager;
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
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;

@SpringBootTest(classes = LojaPixApplicationTests.WebTestConfiguration.class,
    webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
    "spring.autoconfigure.exclude=org.springframework.boot.jdbc.autoconfigure.DataSourceAutoConfiguration",
    "app.cors.allowed-origin=https://loja.example.test"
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
    void servesSwaggerAssetsAndKeepsTheApiContentPolicyRestrictive() throws Exception {
        var page = get("/swagger-ui/index.html");
        assertThat(page.statusCode()).isEqualTo(200);
        assertThat(page.body()).contains("swagger-ui-bundle.js");
        assertThat(page.headers().firstValue("Content-Security-Policy").orElseThrow())
            .contains("script-src 'self'", "frame-ancestors 'none'");
        assertThat(get("/swagger-ui/swagger-ui-bundle.js").statusCode()).isEqualTo(200);
        var initializer = get("/swagger-ui/swagger-initializer.js");
        assertThat(initializer.statusCode()).isEqualTo(200);
        assertThat(initializer.body()).contains("requestInterceptor", "XSRF-TOKEN", "X-XSRF-TOKEN");
        var config = get("/v3/api-docs/swagger-config");
        assertThat(config.statusCode()).isEqualTo(200);
        assertThat(config.body()).contains("/v3/api-docs");

        var spec = get("/v3/api-docs");
        assertThat(spec.statusCode()).isEqualTo(200);
        assertThat(spec.body()).contains("/api/auth/session", "/api/auth/logout", "application/problem+json")
            .doesNotContain("/test-failure", "/actuator/health");
        assertThat(spec.headers().firstValue("Content-Security-Policy").orElseThrow())
            .isEqualTo("default-src 'none'; frame-ancestors 'none'; base-uri 'none'");
        var yaml = get("/v3/api-docs.yaml");
        assertThat(yaml.statusCode()).isEqualTo(200);
        assertThat(yaml.body()).contains("openapi:", "/api/auth/logout:");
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

    @Test
    void returnsSecurityHeadersForApiResponses() throws Exception {
        var headers = get("/actuator/health").headers();
        assertThat(headers.firstValue("X-Content-Type-Options")).contains("nosniff");
        assertThat(headers.firstValue("X-Frame-Options")).contains("DENY");
        assertThat(headers.firstValue("Content-Security-Policy")).contains(
            "default-src 'none'; frame-ancestors 'none'; base-uri 'none'");
        assertThat(headers.firstValue("Referrer-Policy")).contains("no-referrer");
        assertThat(headers.firstValue("Permissions-Policy")).contains("camera=(), microphone=(), geolocation=()");
        assertThat(headers.firstValue("Strict-Transport-Security")).isEmpty();
    }

    @Test
    void allowsCorsOnlyForTheConfiguredOriginAndCheckoutHeaders() throws Exception {
        try (var client = HttpClient.newHttpClient()) {
            var allowed = client.send(preflight("https://loja.example.test"), HttpResponse.BodyHandlers.ofString());
            assertThat(allowed.statusCode()).isEqualTo(200);
            assertThat(allowed.headers().firstValue("Access-Control-Allow-Origin")).contains("https://loja.example.test");
            assertThat(allowed.headers().firstValue("Access-Control-Allow-Headers").orElseThrow())
                .containsIgnoringCase("X-XSRF-TOKEN").containsIgnoringCase("Idempotency-Key");
            assertThat(allowed.headers().firstValue("Access-Control-Allow-Credentials")).contains("true");

            var denied = client.send(preflight("https://outra.example.test"), HttpResponse.BodyHandlers.ofString());
            assertThat(denied.statusCode()).isEqualTo(403);
            assertThat(denied.headers().firstValue("Access-Control-Allow-Origin")).isEmpty();
        }
    }

    @Test
    void limitsCheckoutByConnectionAddressAndReturnsRetryAfter() throws Exception {
        try (var client = HttpClient.newHttpClient()) {
            for (int requestNumber = 0; requestNumber <= 30; requestNumber++) {
                var request = HttpRequest.newBuilder(URI.create("http://localhost:" + port + "/api/orders"))
                    .header("X-Forwarded-For", "192.0.2." + requestNumber)
                    .POST(HttpRequest.BodyPublishers.noBody()).build();
                var response = client.send(request, HttpResponse.BodyHandlers.ofString());
                assertThat(response.statusCode()).isEqualTo(requestNumber < 30 ? 200 : 429);
                if (response.statusCode() == 429) {
                    assertThat(response.headers().firstValue("Retry-After").orElseThrow()).matches("[1-9][0-9]?");
                    assertThat(response.headers().firstValue("Content-Type").orElseThrow())
                        .startsWith("application/problem+json");
                    assertThat(response.body()).contains(requestId(response));
                }
            }
            assertThat(get("/actuator/health").statusCode()).isEqualTo(200);
        }
    }

    @Test
    void sharesTheAccountQuotaAcrossLoginAndRegistration() throws Exception {
        var cookies = new CookieManager();
        try (var client = HttpClient.newBuilder().cookieHandler(cookies).build()) {
            String base = "http://localhost:" + port;
            var session = HttpRequest.newBuilder(URI.create(base + "/api/auth/session")).GET().build();
            assertThat(client.send(session, HttpResponse.BodyHandlers.discarding()).statusCode()).isEqualTo(200);
            String token = cookies.getCookieStore().getCookies().stream()
                .filter(cookie -> cookie.getName().equals("XSRF-TOKEN")).findFirst().orElseThrow().getValue();
            for (int attempt = 0; attempt <= 10; attempt++) {
                String action = attempt % 2 == 0 ? "login" : "register";
                var request = HttpRequest.newBuilder(URI.create(base + "/api/auth/" + action))
                    .header("X-XSRF-TOKEN", token).POST(HttpRequest.BodyPublishers.noBody()).build();
                var response = client.send(request, HttpResponse.BodyHandlers.discarding());
                assertThat(response.statusCode()).isEqualTo(attempt < 10 ? 200 : 429);
            }
        }
    }

    private HttpRequest preflight(String origin) {
        return HttpRequest.newBuilder(URI.create("http://localhost:" + port + "/api/orders"))
            .header("Origin", origin)
            .header("Access-Control-Request-Method", "POST")
            .header("Access-Control-Request-Headers", "Content-Type, Idempotency-Key, X-XSRF-TOKEN")
            .method("OPTIONS", HttpRequest.BodyPublishers.noBody()).build();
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
    @Import({SecurityConfiguration.class, OpenApiConfiguration.class, TestController.class,
        ApiExceptionHandler.class, RequestIdFilter.class})
    static class WebTestConfiguration {
    }

    @RestController
    static class TestController {
        @GetMapping("/api/auth/session")
        void session(CsrfToken token) {
            token.getToken();
        }

        @PostMapping({"/api/auth/login", "/api/auth/register"})
        void accountAction() {
        }

        @PostMapping("/api/orders")
        void createOrder() {
        }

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

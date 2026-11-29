package br.com.lojapix.gateway;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.equalTo;
import static com.github.tomakehurst.wiremock.client.WireMock.equalToJson;
import static com.github.tomakehurst.wiremock.client.WireMock.post;
import static com.github.tomakehurst.wiremock.client.WireMock.postRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.urlEqualTo;
import static com.github.tomakehurst.wiremock.core.WireMockConfiguration.wireMockConfig;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

import br.com.lojapix.payment.PaymentStatus;
import com.github.tomakehurst.wiremock.WireMockServer;
import com.github.tomakehurst.wiremock.client.ResponseDefinitionBuilder;
import java.io.IOException;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Objects;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class JuntosSeFazGatewayTests {
    private static final String PAYMENTS = "/gateway/api/v1/payments";
    private static final String PAYMENT_ID = "payments_42e90553321b777c";
    private static final UUID REFERENCE = UUID.fromString("79cfa112-76e2-40be-8e09-921401bfc131");

    private final WireMockServer server = new WireMockServer(wireMockConfig().bindAddress("127.0.0.1").dynamicPort());

    @BeforeEach
    void startServer() {
        server.start();
    }

    @AfterEach
    void stopServer() {
        server.stop();
    }

    @Test
    void postsCentsAsAnExactDecimalWithBearerAuthentication() throws IOException {
        String body = """
            {"amount":39.90,"currency":"BRL","method":"pix","reference":"%s"}
            """.formatted(REFERENCE);
        server.stubFor(post(urlEqualTo(PAYMENTS))
            .withHeader("Authorization", equalTo("Bearer local-test-token"))
            .withRequestBody(equalToJson(body))
            .willReturn(json(201, fixture("create-pix-201.json"))));

        var result = gateway(Duration.ofSeconds(2)).createPayment(3990, REFERENCE);

        assertThat(result.gatewayPaymentId()).isEqualTo(PAYMENT_ID);
        assertThat(result.status()).contains(PaymentStatus.PENDING);
        assertThat(result.pixCode()).isEqualTo("SIMULATED_PIX_NOT_PAYABLE_" + PAYMENT_ID);
        assertThat(server.getAllServeEvents().getFirst().getRequest().getBodyAsString()).contains("39.90");
    }

    @Test
    void approvesUsingTheGatewayPaymentId() throws IOException {
        server.stubFor(post(urlEqualTo(PAYMENTS + "/" + PAYMENT_ID + "/approve"))
            .withHeader("Authorization", equalTo("Bearer local-test-token"))
            .willReturn(json(200, fixture("approve-payment-200.json"))));

        var result = gateway(Duration.ofSeconds(2)).simulateAction(PAYMENT_ID, PaymentGateway.Action.APPROVE);

        assertThat(result.gatewayPaymentId()).isEqualTo(PAYMENT_ID);
        assertThat(result.status()).contains(PaymentStatus.PAID);
    }

    @ParameterizedTest
    @CsvSource({"401, AUTHENTICATION", "422, REJECTED", "429, RATE_LIMITED", "503, UNAVAILABLE"})
    void translatesSimulatedUpstreamFailuresWithoutRetry(int status, GatewayException.Reason reason) {
        server.stubFor(post(urlEqualTo(PAYMENTS)).willReturn(json(status, "{\"error\":\"upstream-detail\"}")));

        assertThatExceptionOfType(GatewayException.class)
            .isThrownBy(() -> gateway(Duration.ofSeconds(2)).createPayment(3990, REFERENCE))
            .satisfies(failure -> assertThat(failure.reason()).isEqualTo(reason))
            .withMessageNotContaining("upstream-detail");

        server.verify(1, postRequestedFor(urlEqualTo(PAYMENTS)));
    }

    @Test
    void translatesSimulatedTimeout() {
        server.stubFor(post(urlEqualTo(PAYMENTS)).willReturn(aResponse().withFixedDelay(1500).withStatus(201)));

        assertThatExceptionOfType(GatewayException.class)
            .isThrownBy(() -> gateway(Duration.ofMillis(250)).createPayment(3990, REFERENCE))
            .satisfies(failure -> assertThat(failure.reason()).isEqualTo(GatewayException.Reason.TIMEOUT));
    }

    @Test
    void rejectsAnIncompleteCreationResponse() {
        server.stubFor(post(urlEqualTo(PAYMENTS)).willReturn(json(201, "{\"status\":\"pending\"}")));

        assertThatExceptionOfType(GatewayException.class)
            .isThrownBy(() -> gateway(Duration.ofSeconds(2)).createPayment(3990, REFERENCE))
            .satisfies(failure -> assertThat(failure.reason()).isEqualTo(GatewayException.Reason.INVALID_RESPONSE));
    }

    @ParameterizedTest
    @CsvSource({"decline, declined, FAILED", "cancel, cancelled, CANCELED", "expire, expired, EXPIRED"})
    void acceptsOtherDocumentedSimulationActions(String action, String upstream, PaymentStatus expected) {
        var body = """
            {"id":"%s","status":"%s"}
            """.formatted(PAYMENT_ID, upstream);
        server.stubFor(post(urlEqualTo(PAYMENTS + "/" + PAYMENT_ID + "/" + action)).willReturn(json(200, body)));

        var result = gateway(Duration.ofSeconds(2)).simulateAction(PAYMENT_ID,
            PaymentGateway.Action.valueOf(action.toUpperCase(java.util.Locale.ROOT)));

        assertThat(result.status()).contains(expected);
    }

    @Test
    void rejectsASimulationResponseForADifferentPayment() {
        server.stubFor(post(urlEqualTo(PAYMENTS + "/" + PAYMENT_ID + "/approve"))
            .willReturn(json(200, "{\"id\":\"payments_other\",\"status\":\"approved\"}")));

        assertThatExceptionOfType(GatewayException.class)
            .isThrownBy(() -> gateway(Duration.ofSeconds(2)).simulateAction(PAYMENT_ID, PaymentGateway.Action.APPROVE))
            .satisfies(failure -> assertThat(failure.reason()).isEqualTo(GatewayException.Reason.INVALID_RESPONSE));
    }

    @Test
    void leavesUnknownStatusUnmappedInTheResponse() {
        var body = """
            {"id":"%s","status":"unknown","pix_code":"test-pix"}
            """.formatted(PAYMENT_ID);
        server.stubFor(post(urlEqualTo(PAYMENTS)).willReturn(json(201, body)));

        assertThat(gateway(Duration.ofSeconds(2)).createPayment(3990, REFERENCE).status()).isEmpty();
    }

    private JuntosSeFazGateway gateway(Duration readTimeout) {
        return new JuntosSeFazGateway(URI.create("http://127.0.0.1:" + server.port() + "/gateway/api/v1"),
            "local-test-token", Duration.ofSeconds(2), readTimeout);
    }

    private static ResponseDefinitionBuilder json(int status, String body) {
        return aResponse().withStatus(status).withHeader("Content-Type", "application/json").withBody(body);
    }

    private static String fixture(String file) throws IOException {
        try (var stream = JuntosSeFazGatewayTests.class.getResourceAsStream("/gateway/" + file)) {
            return new String(Objects.requireNonNull(stream).readAllBytes(), StandardCharsets.UTF_8);
        }
    }
}

package br.com.lojapix;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import br.com.lojapix.gateway.FakePaymentGateway;
import br.com.lojapix.gateway.GatewayException;
import br.com.lojapix.gateway.PaymentGateway;
import br.com.lojapix.payment.PaymentStatus;
import java.net.CookieManager;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.ArgumentCaptor;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import tools.jackson.databind.ObjectMapper;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
    "gateway.token=checkout-test", "gateway.simulation-enabled=true",
    "gateway.base-url=https://www.juntosefaz.com.br/gateway/api/v1", "app.rate-limit.checkout=100", "app.rate-limit.account=100"
})
class CheckoutIT {
    private static final PostgresTestDatabase DATABASE = new PostgresTestDatabase();
    private static final ObjectMapper JSON = new ObjectMapper();
    private static final String CHECKOUT = """
        {"productId":1,"payerName":"Pessoa Teste","payerEmail":"teste@example.test","method":"pix","amountCents":1}
        """;

    @LocalServerPort
    private int port;

    private CookieManager checkoutCookies;

    @MockitoBean
    private PaymentGateway gateway;

    @DynamicPropertySource
    static void configureDatabase(DynamicPropertyRegistry registry) {
        DATABASE.configure(registry);
    }

    @AfterAll
    static void stopDatabase() {
        DATABASE.stop();
    }

    @Test
    void exposesCatalogAndCreatesThenReadsAndReplaysAValidatedCheckout() throws Exception {
        when(gateway.createPayment(anyLong(), any())).thenAnswer(call ->
            new FakePaymentGateway().createPayment(call.getArgument(0), call.getArgument(1)));

        String key = key();
        try (var client = authenticatedClient()) {
            var catalog = send(client, request("/api/products", null).GET().build());
            assertThat(catalog.statusCode()).isEqualTo(200);
            var products = JSON.readTree(catalog.body());
            assertThat(products.size()).isEqualTo(3);
            assertThat(products.get(0).get("priceCents").asLong()).isEqualTo(1990);

            var created = send(client, post(key, CHECKOUT));
            assertThat(created.statusCode()).isEqualTo(201);
            var body = JSON.readTree(created.body());
            String id = body.get("id").asText();
            assertThat(body.get("amountCents").asLong()).isEqualTo(1990);
            assertThat(body.get("status").asText()).isEqualTo("PENDING");
            assertThat(body.get("pixCode").asText()).startsWith("SIMULATED_PIX_NOT_PAYABLE_");
            assertThat(created.headers().firstValue("Location")).contains("/api/orders/" + id);
            assertThat(created.body()).doesNotContain("teste@example.test", key);

            var loaded = send(client, request("/api/orders/" + id, key).GET().build());
            assertThat(loaded.statusCode()).isEqualTo(200);
            assertThat(JSON.readTree(loaded.body())).isEqualTo(body);
            assertThat(send(client, request("/api/orders/" + id, key()).GET().build()).statusCode()).isEqualTo(200);
            assertThat(send(client, request("/api/orders/" + id, null).GET().build()).statusCode()).isEqualTo(200);

            var replay = send(client, post(key, CHECKOUT));
            assertThat(replay.statusCode()).isEqualTo(200);
            assertThat(JSON.readTree(replay.body())).isEqualTo(body);
            var conflict = send(client, post(key, CHECKOUT.replace("Pessoa Teste", "Outra Pessoa")));
            assertThat(conflict.statusCode()).isEqualTo(409);
            verify(gateway).createPayment(1990L, UUID.fromString(id));
        }
    }

    @Test
    void requiresLoginAndChargesTheCartOnceAtServerPrices() throws Exception {
        String key = key();
        String cart = CHECKOUT.replace("\"productId\":1", "\"productIds\":[2,1]");
        when(gateway.createPayment(anyLong(), any())).thenAnswer(call ->
            new FakePaymentGateway().createPayment(call.getArgument(0), call.getArgument(1)));
        try (var guest = HttpClient.newHttpClient()) {
            assertThat(send(guest, request("/api/products", null).GET().build()).statusCode()).isEqualTo(401);
            assertThat(send(guest, post(key, cart)).statusCode()).isEqualTo(401);
            verifyNoInteractions(gateway);
        }
        try (var client = authenticatedClient()) {
            assertThat(send(client, post(key, cart.replace("[2,1]", "[1,1]"))).statusCode()).isEqualTo(400);
            assertThat(send(client, post(key, cart.replace("[2,1]", "[1,999]"))).statusCode()).isEqualTo(404);
            var created = send(client, post(key, cart));
            assertThat(created.statusCode()).isEqualTo(201);
            var order = JSON.readTree(created.body());
            assertThat(order.get("amountCents").asLong()).isEqualTo(4980);
            assertThat(order.get("items").size()).isEqualTo(2);
            assertThat(order.get("items").get(0).get("priceCents").asLong()).isEqualTo(1990);
            var replay = send(client, post(key, cart.replace("[2,1]", "[1,2]")));
            assertThat(replay.statusCode()).isEqualTo(200);
            assertThat(JSON.readTree(replay.body())).isEqualTo(order);
            var history = send(client, request("/api/orders", null).GET().build());
            assertThat(JSON.readTree(history.body()).get("orders").get(0).get("itemCount").asInt()).isEqualTo(2);
            verify(gateway).createPayment(4980L, UUID.fromString(order.get("id").asText()));
        }
    }

    @Test
    void rejectsInvalidCheckoutInputsBeforeCallingGateway() throws Exception {
        try (var client = authenticatedClient()) {
            assertThat(send(client, post(null, CHECKOUT)).statusCode()).isEqualTo(400);
            assertThat(send(client, post("short-key", CHECKOUT)).statusCode()).isEqualTo(400);
            assertThat(send(client, post(key(), CHECKOUT.replace("teste@example.test", "invalid"))).statusCode())
                .isEqualTo(400);
            assertThat(send(client, post(key(), CHECKOUT.replace("\"pix\"", "\"card\""))).statusCode())
                .isEqualTo(400);
            assertThat(send(client, post(key(), CHECKOUT.replace("\"productId\":1", "\"productId\":999"))).statusCode())
                .isEqualTo(404);
        }
        verifyNoInteractions(gateway);
    }

    @Test
    void persistsFailureAndDoesNotResubmitATimedOutPayment() throws Exception {
        when(gateway.createPayment(anyLong(), any()))
            .thenThrow(new GatewayException(GatewayException.Reason.TIMEOUT));

        String key = key();
        try (var client = authenticatedClient()) {
            assertThat(send(client, post(key, CHECKOUT)).statusCode()).isEqualTo(504);
            assertThat(send(client, post(key, CHECKOUT)).statusCode()).isEqualTo(504);
            var orderId = ArgumentCaptor.forClass(UUID.class);
            verify(gateway).createPayment(anyLong(), orderId.capture());

            var stored = send(client, request("/api/orders/" + orderId.getValue(), key).GET().build());
            assertThat(stored.statusCode()).isEqualTo(200);
            var body = JSON.readTree(stored.body());
            assertThat(body.get("status").asText()).isEqualTo("FAILED");
            assertThat(body.get("paymentStatus").asText()).isEqualTo("FAILED");
        }
    }

    @Test
    void reservesTheKeyBeforeCallingGatewayAndRejectsConcurrentReplay() throws Exception {
        var gatewayEntered = new CountDownLatch(1);
        var releaseGateway = new CountDownLatch(1);
        when(gateway.createPayment(anyLong(), any())).thenAnswer(call -> {
            gatewayEntered.countDown();
            assertThat(releaseGateway.await(8, TimeUnit.SECONDS)).isTrue();
            return new FakePaymentGateway().createPayment(call.getArgument(0), call.getArgument(1));
        });

        String key = key();
        try (var client = authenticatedClient()) {
            var first = client.sendAsync(post(key, CHECKOUT), HttpResponse.BodyHandlers.ofString());
            try {
                assertThat(gatewayEntered.await(5, TimeUnit.SECONDS)).isTrue();
                assertThat(send(client, post(key, CHECKOUT)).statusCode()).isEqualTo(409);
            } finally {
                releaseGateway.countDown();
            }
            assertThat(first.get(5, TimeUnit.SECONDS).statusCode()).isEqualTo(201);
        }
        verify(gateway, times(1)).createPayment(anyLong(), any());
    }

    @Test
    void persistsAnImmediateApprovalOnBothOrderAndPayment() throws Exception {
        when(gateway.createPayment(anyLong(), any())).thenReturn(
            new PaymentGateway.Result("approved-checkout", Optional.of(PaymentStatus.PAID), "test-pix"));

        String key = key();
        try (var client = authenticatedClient()) {
            var created = send(client, post(key, CHECKOUT));
            assertThat(created.statusCode()).isEqualTo(201);
            var id = JSON.readTree(created.body()).get("id").asText();
            var stored = send(client, request("/api/orders/" + id, key).GET().build());
            assertThat(stored.statusCode()).isEqualTo(200);
            var body = JSON.readTree(stored.body());
            assertThat(body.get("status").asText()).isEqualTo("PAID");
            assertThat(body.get("paymentStatus").asText()).isEqualTo("PAID");
        }
    }

    @ParameterizedTest
    @CsvSource({"approve,PAID", "decline,FAILED", "cancel,CANCELED", "expire,EXPIRED"})
    void simulatesAndPersistsAnAuthorizedPendingOrder(String action, PaymentStatus expected) throws Exception {
        String paymentId = UUID.randomUUID().toString();
        when(gateway.createPayment(anyLong(), any())).thenReturn(
            new PaymentGateway.Result(paymentId, Optional.of(PaymentStatus.PENDING), "test-pix"));
        when(gateway.simulateAction(any(), any())).thenReturn(
            new PaymentGateway.Result(paymentId, Optional.of(expected), null));

        String key = key();
        try (var client = authenticatedClient()) {
            var created = JSON.readTree(send(client, post(key, CHECKOUT)).body());
            String path = "/api/orders/" + created.get("id").asText();
            assertThat(send(client, simulate(path, key(), action)).statusCode()).isEqualTo(404);
            assertThat(send(client, simulate(path, null, action)).statusCode()).isEqualTo(404);
            assertThat(send(client, simulate(path, key, "refund")).statusCode()).isEqualTo(400);

            var response = send(client, simulate(path, key, action));
            assertThat(response.statusCode()).isEqualTo(200);
            assertThat(created.get("simulationEnabled").asBoolean()).isTrue();
            var body = JSON.readTree(response.body());
            assertThat(body.get("status").asText()).isEqualTo(expected.name());
            assertThat(body.get("paymentStatus").asText()).isEqualTo(expected.name());
            assertThat(body.get("pixCode").asText()).isEqualTo("test-pix");
            assertThat(JSON.readTree(send(client, request(path, key).GET().build()).body())).isEqualTo(body);
            assertThat(send(client, simulate(path, key, action)).statusCode()).isEqualTo(409);
            verify(gateway).simulateAction(paymentId, PaymentGateway.Action.valueOf(
                action.toUpperCase(Locale.ROOT)));
            verify(gateway, times(1)).simulateAction(any(), any());
        }
    }

    @Test
    void keepsThePendingStatusWhenSimulationFailsOrReturnsAnUnexpectedStatus() throws Exception {
        String paymentId = "failed-simulation";
        when(gateway.createPayment(anyLong(), any())).thenReturn(
            new PaymentGateway.Result(paymentId, Optional.of(PaymentStatus.PENDING), "test-pix"));
        when(gateway.simulateAction(paymentId, PaymentGateway.Action.APPROVE))
            .thenThrow(new GatewayException(GatewayException.Reason.TIMEOUT))
            .thenReturn(new PaymentGateway.Result(paymentId, Optional.of(PaymentStatus.CANCELED), null));

        String key = key();
        try (var client = authenticatedClient()) {
            var created = JSON.readTree(send(client, post(key, CHECKOUT)).body());
            String path = "/api/orders/" + created.get("id").asText();
            assertThat(send(client, simulate(path, key, "approve")).statusCode()).isEqualTo(504);
            assertThat(send(client, simulate(path, key, "approve")).statusCode()).isEqualTo(502);
            var stored = JSON.readTree(send(client, request(path, key).GET().build()).body());
            assertThat(stored.get("status").asText()).isEqualTo("PENDING");
            assertThat(stored.get("paymentStatus").asText()).isEqualTo("PENDING");
        }
    }

    @Test
    void concurrentSimulationActionsOnlyApplyOneOutcome() throws Exception {
        String paymentId = "concurrent-simulation";
        var gatewayEntered = new CountDownLatch(1);
        var releaseGateway = new CountDownLatch(1);
        when(gateway.createPayment(anyLong(), any())).thenReturn(
            new PaymentGateway.Result(paymentId, Optional.of(PaymentStatus.PENDING), "test-pix"));
        when(gateway.simulateAction(paymentId, PaymentGateway.Action.APPROVE)).thenAnswer(call -> {
            gatewayEntered.countDown();
            assertThat(releaseGateway.await(8, TimeUnit.SECONDS)).isTrue();
            return new PaymentGateway.Result(paymentId, Optional.of(PaymentStatus.PAID), null);
        });

        String key = key();
        try (var client = authenticatedClient()) {
            var created = JSON.readTree(send(client, post(key, CHECKOUT)).body());
            String path = "/api/orders/" + created.get("id").asText();
            var first = client.sendAsync(simulate(path, key, "approve"), HttpResponse.BodyHandlers.ofString());
            try {
                assertThat(gatewayEntered.await(5, TimeUnit.SECONDS)).isTrue();
                var competing = client.sendAsync(simulate(path, key, "cancel"), HttpResponse.BodyHandlers.ofString());
                var pending = send(client, request(path, key).GET().build());
                assertThat(JSON.readTree(pending.body()).get("status").asText()).isEqualTo("PENDING");
                releaseGateway.countDown();
                assertThat(first.get(5, TimeUnit.SECONDS).statusCode()).isEqualTo(200);
                assertThat(competing.get(5, TimeUnit.SECONDS).statusCode()).isEqualTo(409);
                verify(gateway, times(1)).simulateAction(any(), any());
            } finally {
                releaseGateway.countDown();
            }
        }
    }

    @Test
    void protectsAccountHistoryAndOrderOwnershipAcrossSessions() throws Exception {
        when(gateway.createPayment(anyLong(), any())).thenAnswer(call ->
            new FakePaymentGateway().createPayment(call.getArgument(0), call.getArgument(1)));
        var ownerCookies = new CookieManager();
        var otherCookies = new CookieManager();
        String key = key();
        try (var owner = HttpClient.newBuilder().cookieHandler(ownerCookies).build();
             var other = HttpClient.newBuilder().cookieHandler(otherCookies).build();
             var guest = HttpClient.newHttpClient()) {
            assertThat(send(guest, request("/api/orders", null).GET().build()).statusCode()).isEqualTo(401);
            assertThat(accountPost(owner, "register", credentials("owner"), null).statusCode()).isEqualTo(403);
            assertThat(send(owner, request("/api/auth/session", null).GET().build()).statusCode()).isEqualTo(200);
            assertThat(accountPost(owner, "register", credentials("owner"), csrf(ownerCookies)).statusCode())
                .isEqualTo(201);
            assertThat(accountPost(owner, "register", credentials("owner"), csrf(ownerCookies)).statusCode())
                .isEqualTo(409);
            assertThat(accountPost(owner, "login", credentials("missing"), csrf(ownerCookies)).statusCode())
                .isEqualTo(401);
            assertThat(accountPost(owner, "login", credentials("owner"), csrf(ownerCookies)).statusCode())
                .isEqualTo(200);
            assertThat(send(owner, post(key, CHECKOUT)).statusCode()).isEqualTo(403);
            var created = send(owner, request("/api/orders", key).header("Content-Type", "application/json")
                .header("X-XSRF-TOKEN", csrf(ownerCookies)).POST(HttpRequest.BodyPublishers.ofString(CHECKOUT)).build());
            assertThat(created.statusCode()).isEqualTo(201);
            String id = JSON.readTree(created.body()).get("id").asText();
            String path = "/api/orders/" + id;
            assertThat(send(owner, request(path, null).GET().build()).statusCode()).isEqualTo(200);
            assertThat(send(guest, request(path, key).GET().build()).statusCode()).isEqualTo(404);
            assertThat(send(guest, post(key, CHECKOUT)).statusCode()).isEqualTo(401);
            assertThat(send(guest, simulate(path, key, "approve")).statusCode()).isEqualTo(404);
            var history = send(owner, request("/api/orders", null).GET().build());
            assertThat(history.statusCode()).isEqualTo(200);
            assertThat(JSON.readTree(history.body()).get("orders").size()).isEqualTo(1);
            assertThat(history.body()).contains(id).doesNotContain(key, "pixCode", "owner@example.test");

            send(other, request("/api/auth/session", null).GET().build());
            assertThat(accountPost(other, "register", credentials("other"), csrf(otherCookies)).statusCode())
                .isEqualTo(201);
            assertThat(accountPost(other, "login", credentials("other"), csrf(otherCookies)).statusCode())
                .isEqualTo(200);
            assertThat(send(other, request(path, key).GET().build()).statusCode()).isEqualTo(404);
            assertThat(send(other, request(path + "/simulate", key).header("Content-Type", "application/json")
                .header("X-XSRF-TOKEN", csrf(otherCookies))
                .POST(HttpRequest.BodyPublishers.ofString("{\"action\":\"approve\"}")).build()).statusCode())
                .isEqualTo(404);
            assertThat(send(other, request("/api/orders", null).GET().build()).body()).doesNotContain(id);
            assertThat(accountPost(owner, "logout", "", csrf(ownerCookies)).statusCode()).isEqualTo(204);
            assertThat(send(owner, request("/api/orders", null).GET().build()).statusCode()).isEqualTo(401);
            assertThat(send(owner, request("/api/orders", key()).header("Content-Type", "application/json")
                .header("X-Account-Checkout", "true")
                .POST(HttpRequest.BodyPublishers.ofString(CHECKOUT)).build()).statusCode()).isEqualTo(401);
            verify(gateway, times(1)).createPayment(anyLong(), any());
        }
    }

    private HttpResponse<String> accountPost(HttpClient client, String action, String body, String csrf)
        throws Exception {
        var builder = request("/api/auth/" + action, null).header("Content-Type", "application/json");
        if (csrf != null) {
            builder.header("X-XSRF-TOKEN", csrf);
        }
        return send(client, builder.POST(HttpRequest.BodyPublishers.ofString(body)).build());
    }

    private static String credentials(String alias) {
        return "{\"email\":\"" + alias + "@example.test\",\"password\":\"senha-de-teste-123\"}";
    }

    private static String csrf(CookieManager cookies) {
        return cookies.getCookieStore().getCookies().stream().filter(cookie -> cookie.getName().equals("XSRF-TOKEN"))
            .findFirst().orElseThrow().getValue();
    }

    private HttpRequest simulate(String path, String key, String action) {
        return checkoutRequest(path + "/simulate", key).header("Content-Type", "application/json")
            .POST(HttpRequest.BodyPublishers.ofString("{\"action\":\"" + action + "\"}")).build();
    }

    private HttpRequest post(String key, String body) {
        return checkoutRequest("/api/orders", key).header("Content-Type", "application/json")
            .POST(HttpRequest.BodyPublishers.ofString(body)).build();
    }

    private HttpClient authenticatedClient() throws Exception {
        checkoutCookies = new CookieManager();
        var client = HttpClient.newBuilder().cookieHandler(checkoutCookies).build();
        try {
            var credentials = credentials(key());
            assertThat(send(client, request("/api/auth/session", null).GET().build()).statusCode()).isEqualTo(200);
            assertThat(accountPost(client, "register", credentials, csrf(checkoutCookies)).statusCode()).isEqualTo(201);
            assertThat(accountPost(client, "login", credentials, csrf(checkoutCookies)).statusCode()).isEqualTo(200);
            return client;
        } catch (Exception | AssertionError failure) {
            client.close();
            throw failure;
        }
    }

    private HttpRequest.Builder checkoutRequest(String path, String key) {
        var builder = request(path, key);
        return checkoutCookies == null ? builder : builder.header("X-XSRF-TOKEN", csrf(checkoutCookies));
    }

    private HttpRequest.Builder request(String path, String key) {
        var builder = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + path))
            .timeout(Duration.ofSeconds(10));
        return key == null ? builder : builder.header("Idempotency-Key", key);
    }

    private static HttpResponse<String> send(HttpClient client, HttpRequest request) throws Exception {
        return client.send(request, HttpResponse.BodyHandlers.ofString());
    }

    private static String key() {
        return UUID.randomUUID().toString();
    }
}

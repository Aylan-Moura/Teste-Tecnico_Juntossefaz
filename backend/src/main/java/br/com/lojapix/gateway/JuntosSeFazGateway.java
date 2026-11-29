package br.com.lojapix.gateway;

import br.com.lojapix.config.GatewayProperties;
import br.com.lojapix.gateway.GatewayException.Reason;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.math.BigDecimal;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpTimeoutException;
import java.time.Duration;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.regex.Pattern;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

@Component
public class JuntosSeFazGateway implements PaymentGateway {
    private static final Pattern PAYMENT_ID = Pattern.compile("[A-Za-z0-9_-]{1,128}");

    private final RestClient client;
    private final GatewayRateLimiter rateLimiter = new GatewayRateLimiter(System::nanoTime);

    @Autowired
    public JuntosSeFazGateway(GatewayProperties properties) {
        this(properties.baseUrl(), properties.token(), Duration.ofSeconds(2), Duration.ofSeconds(5));
    }

    JuntosSeFazGateway(URI baseUrl, String token, Duration connectTimeout, Duration readTimeout) {
        var httpClient = HttpClient.newBuilder()
            .connectTimeout(connectTimeout)
            .version(HttpClient.Version.HTTP_1_1)
            .followRedirects(HttpClient.Redirect.NEVER)
            .build();
        var factory = new JdkClientHttpRequestFactory(httpClient);
        factory.setReadTimeout(readTimeout);
        client = RestClient.builder()
            .baseUrl(baseUrl.toString())
            .requestFactory(factory)
            .defaultHeaders(headers -> headers.setBearerAuth(token))
            .defaultHeader(HttpHeaders.ACCEPT, MediaType.APPLICATION_JSON_VALUE)
            .defaultStatusHandler(status -> !status.is2xxSuccessful(), (request, response) -> {
                throw new GatewayException(classify(response.getStatusCode().value()));
            })
            .build();
    }

    @Override
    public Result createPayment(long amountCents, UUID orderId) {
        if (amountCents <= 0) {
            throw new IllegalArgumentException("O valor em centavos deve ser positivo.");
        }
        var body = new CreatePaymentRequest(BigDecimal.valueOf(amountCents, 2), "BRL", "pix",
            Objects.requireNonNull(orderId));
        var response = post(body, "payments");
        if (response.pixCode() == null || response.pixCode().isBlank()) {
            throw new GatewayException(Reason.INVALID_RESPONSE);
        }
        return response.toResult();
    }

    @Override
    public Result simulateAction(String gatewayPaymentId, Action action) {
        if (!isValidId(gatewayPaymentId)) {
            throw new IllegalArgumentException("Identificador de pagamento inválido.");
        }
        var response = post(Map.of(), "payments", gatewayPaymentId, action.name().toLowerCase(Locale.ROOT));
        if (!gatewayPaymentId.equals(response.id())) {
            throw new GatewayException(Reason.INVALID_RESPONSE);
        }
        return response.toResult();
    }

    private GatewayResponse post(Object body, String... path) {
        rateLimiter.acquire();
        try {
            var response = client.post()
                .uri(builder -> builder.pathSegment(path).build())
                .contentType(MediaType.APPLICATION_JSON)
                .body(body)
                .retrieve()
                .body(GatewayResponse.class);
            if (response == null || !isValidId(response.id()) || response.status() == null) {
                throw new GatewayException(Reason.INVALID_RESPONSE);
            }
            return response;
        } catch (ResourceAccessException exception) {
            throw new GatewayException(exception.contains(HttpTimeoutException.class)
                ? Reason.TIMEOUT : Reason.UNAVAILABLE);
        } catch (RestClientException exception) {
            throw new GatewayException(Reason.INVALID_RESPONSE);
        }
    }

    private static boolean isValidId(String id) {
        return id != null && PAYMENT_ID.matcher(id).matches();
    }

    private static Reason classify(int code) {
        return switch (code) {
            case 401, 403 -> Reason.AUTHENTICATION;
            case 400, 422 -> Reason.REJECTED;
            case 429 -> Reason.RATE_LIMITED;
            case 500, 502, 503, 504 -> Reason.UNAVAILABLE;
            default -> Reason.INVALID_RESPONSE;
        };
    }

    private record CreatePaymentRequest(BigDecimal amount, String currency, String method, UUID reference) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    private record GatewayResponse(String id, String status, @JsonProperty("pix_code") String pixCode) {
        Result toResult() {
            return new Result(id, GatewayPaymentStatusMapper.map(status), pixCode);
        }
    }
}

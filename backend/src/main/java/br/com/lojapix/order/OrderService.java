package br.com.lojapix.order;

import br.com.lojapix.config.GatewayProperties;
import br.com.lojapix.gateway.GatewayException;
import br.com.lojapix.gateway.PaymentGateway;
import br.com.lojapix.payment.Payment;
import br.com.lojapix.payment.PaymentRepository;
import br.com.lojapix.payment.PaymentStatus;
import br.com.lojapix.product.ProductRepository;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Comparator;
import java.util.HexFormat;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.UUID;
import java.util.regex.Pattern;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.server.ResponseStatusException;

@Service
public class OrderService {
    private static final int HISTORY_PAGE_SIZE = 20;
    private static final Pattern CHECKOUT_KEY = Pattern.compile(
        "[0-9a-f]{8}-[0-9a-f]{4}-4[0-9a-f]{3}-[89ab][0-9a-f]{3}-[0-9a-f]{12}", Pattern.CASE_INSENSITIVE);

    private final OrderRepository orders;
    private final ProductRepository products;
    private final PaymentRepository payments;
    private final PaymentGateway gateway;
    private final GatewayProperties gatewayProperties;
    private final TransactionTemplate transaction;

    public OrderService(
        OrderRepository orders, ProductRepository products, PaymentRepository payments, PaymentGateway gateway,
        GatewayProperties gatewayProperties, PlatformTransactionManager transactionManager
    ) {
        this.orders = orders;
        this.products = products;
        this.payments = payments;
        this.gateway = gateway;
        this.gatewayProperties = gatewayProperties;
        this.transaction = new TransactionTemplate(transactionManager);
    }

    public Creation create(String key, CreateOrderRequest request, UUID ownerId) {
        if (!isCheckoutKey(key)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Idempotency-Key deve ser um UUID v4.");
        }
        String normalized = key.toLowerCase(Locale.ROOT);
        String storedKey = digest(normalized);
        var productIds = checkoutProducts(request);
        var productKey = productIds.size() == 1 ? productIds.getFirst().toString() : productIds.toString();
        String fingerprint = digest(String.join("\u0000", normalized, productKey,
            request.payerEmail().strip(), request.payerName().strip()));
        var attempt = reserve(storedKey, fingerprint, productIds, ownerId);

        if (attempt.replay() != null) {
            return new Creation(attempt.replay(), false);
        }

        PaymentGateway.Result response;
        try {
            response = gateway.createPayment(attempt.amountCents(), attempt.orderId());
        } catch (GatewayException failure) {
            transaction.executeWithoutResult(status -> {
                var payment = payments.findById(attempt.paymentId()).orElseThrow();
                payment.recordGatewayFailure(failure.reason().name());
                transition(payment, PaymentStatus.FAILED);
            });
            throw failure;
        }

        return transaction.execute(status -> {
            var payment = payments.findById(attempt.paymentId()).orElseThrow();
            payment.recordGatewayPayment(response.gatewayPaymentId(), response.pixCode());
            response.status().ifPresent(next -> transition(payment, next));
            return new Creation(responseFor(payment), true);
        });
    }

    public OrderHistory history(UUID ownerId, int page) {
        if (page < 0 || page > Integer.MAX_VALUE / HISTORY_PAGE_SIZE) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Página inválida.");
        }
        var result = orders.history(ownerId, PageRequest.of(page, HISTORY_PAGE_SIZE));
        return new OrderHistory(result.getContent(), result.hasNext());
    }

    public OrderResponse get(UUID orderId, String key, UUID ownerId) {
        if (ownerId != null) {
            return transaction.execute(status -> payments.findFirstByOrderIdAndOrderOwnerIdOrderByCreatedAtDescIdDesc(
                orderId, ownerId).map(this::responseFor).orElseThrow(OrderService::orderNotFound));
        }
        if (!isCheckoutKey(key)) {
            throw orderNotFound();
        }
        String storedKey = digest(key.toLowerCase(Locale.ROOT));
        return transaction.execute(status -> payments.findByOrderIdAndIdempotencyKey(orderId, storedKey)
            .filter(payment -> payment.getOrder().getOwnerId() == null)
            .map(this::responseFor).orElseThrow(OrderService::orderNotFound));
    }

    public OrderResponse simulate(UUID orderId, String key, PaymentGateway.Action action, UUID ownerId) {
        if (!gatewayProperties.isSimulationAvailable() || !isCheckoutKey(key)) {
            throw orderNotFound();
        }
        String storedKey = digest(key.toLowerCase(Locale.ROOT));
        var expected = switch (action) {
            case APPROVE -> PaymentStatus.PAID;
            case DECLINE -> PaymentStatus.FAILED;
            case CANCEL -> PaymentStatus.CANCELED;
            case EXPIRE -> PaymentStatus.EXPIRED;
        };
        return transaction.execute(status -> {
            // Serializa ações concorrentes sobre o mesmo pagamento até a confirmação do sandbox.
            var payment = payments.lockForSimulation(orderId, storedKey)
                .filter(item -> Objects.equals(item.getOrder().getOwnerId(), ownerId))
                .orElseThrow(OrderService::orderNotFound);
            String gatewayId = payment.getGatewayPaymentId();
            if (gatewayId == null || payment.getStatus() != PaymentStatus.PENDING
                || payment.getOrder().getStatus() != PaymentStatus.PENDING) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "Somente pagamentos Pix pendentes podem ser simulados.");
            }
            var result = gateway.simulateAction(gatewayId, action);
            if (!gatewayId.equals(result.gatewayPaymentId()) || result.status().orElse(null) != expected) {
                throw new GatewayException(GatewayException.Reason.INVALID_RESPONSE);
            }
            transition(payment, expected);
            return responseFor(payment);
        });
    }

    private static List<Long> checkoutProducts(CreateOrderRequest request) {
        if (request.productIds() == null && request.productId() != null) {
            return List.of(request.productId());
        }
        if (request.productIds() == null || request.productId() != null
            || request.productIds().stream().distinct().count() != request.productIds().size()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Informe os produtos do carrinho sem repetir itens.");
        }
        return request.productIds().stream().sorted().toList();
    }

    private Attempt reserve(String storedKey, String fingerprint, List<Long> productIds, UUID ownerId) {
        try {
            return transaction.execute(status -> {
                var existing = payments.findByIdempotencyKey(storedKey);
                if (existing.isPresent()) {
                    return replay(existing.get(), fingerprint, ownerId);
                }
                var catalog = products.findAllById(productIds).stream()
                    .filter(item -> item.isActive())
                    .sorted(Comparator.comparing(item -> item.getId())).toList();
                if (catalog.size() != productIds.size()) {
                    throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Produto indisponível.");
                }
                var order = orders.save(new Order(catalog, ownerId));
                var payment = payments.saveAndFlush(new Payment(order, storedKey, fingerprint));
                return new Attempt(order.getId(), payment.getId(), payment.getAmountCents(), null);
            });
        } catch (DataIntegrityViolationException failure) {
            // A disputa pela chave reverte a reserva perdedora antes de consultar a reserva vencedora.
            return transaction.execute(status -> payments.findByIdempotencyKey(storedKey)
                .map(payment -> replay(payment, fingerprint, ownerId)).orElseThrow(() -> failure));
        }
    }

    private Attempt replay(Payment payment, String fingerprint, UUID ownerId) {
        if (!Objects.equals(payment.getOrder().getOwnerId(), ownerId)
            || !fingerprint.equals(payment.getCheckoutFingerprint())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "A chave já foi usada com outros dados.");
        }
        if (payment.getGatewayFailure() != null) {
            throw new GatewayException(GatewayException.Reason.valueOf(payment.getGatewayFailure()));
        }
        if (payment.getGatewayPaymentId() == null) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "O processamento desse pagamento está pendente.");
        }
        return new Attempt(null, null, 0, responseFor(payment));
    }

    private OrderResponse responseFor(Payment payment) {
        return OrderResponse.from(payment, gatewayProperties.isSimulationAvailable());
    }

    private static void transition(Payment payment, PaymentStatus next) {
        payment.transitionTo(next);
        payment.getOrder().transitionTo(next);
    }

    private static boolean isCheckoutKey(String key) {
        return key != null && CHECKOUT_KEY.matcher(key).matches();
    }

    private static String digest(String value) {
        try {
            byte[] hash = MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash);
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 indisponível.", exception);
        }
    }

    private static ResponseStatusException orderNotFound() {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, "Pedido não encontrado.");
    }

    public record Creation(OrderResponse order, boolean created) {
    }

    private record Attempt(UUID orderId, UUID paymentId, long amountCents, OrderResponse replay) {
    }
}

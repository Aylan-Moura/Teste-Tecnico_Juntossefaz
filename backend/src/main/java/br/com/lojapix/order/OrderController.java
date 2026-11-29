package br.com.lojapix.order;

import br.com.lojapix.gateway.PaymentGateway;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import java.net.URI;
import java.util.Locale;
import java.util.UUID;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/orders")
public class OrderController {
    private static final String IDEMPOTENCY_KEY = "Idempotency-Key";

    private final OrderService orders;

    public OrderController(OrderService orders) {
        this.orders = orders;
    }

    @PostMapping
    public ResponseEntity<OrderResponse> create(
        @RequestHeader(IDEMPOTENCY_KEY) String key, @Valid @RequestBody CreateOrderRequest request
    ) {
        var result = orders.create(key, request);
        var response = result.created()
            ? ResponseEntity.created(URI.create("/api/orders/" + result.order().id()))
            : ResponseEntity.ok();
        return response.cacheControl(CacheControl.noStore()).body(result.order());
    }

    @GetMapping("/{id}")
    public ResponseEntity<OrderResponse> get(
        @PathVariable UUID id, @RequestHeader(name = IDEMPOTENCY_KEY, required = false) String key
    ) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(orders.get(id, key));
    }

    @PostMapping("/{id}/simulate")
    public ResponseEntity<OrderResponse> simulate(
        @PathVariable UUID id, @RequestHeader(name = IDEMPOTENCY_KEY, required = false) String key,
        @Valid @RequestBody SimulationRequest request
    ) {
        var action = PaymentGateway.Action.valueOf(request.action().toUpperCase(Locale.ROOT));
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(orders.simulate(id, key, action));
    }

    public record SimulationRequest(@NotBlank @Pattern(regexp = "approve|decline|cancel|expire") String action) {
    }
}

package br.com.lojapix.order;

import br.com.lojapix.payment.Payment;
import br.com.lojapix.payment.PaymentStatus;
import java.util.List;
import java.util.UUID;

public record OrderResponse(
    UUID id, Long productId, long amountCents, String currency, PaymentStatus status,
    PaymentStatus paymentStatus, String pixCode, boolean simulationEnabled, List<Item> items
) {
    static OrderResponse from(Payment payment, boolean simulationEnabled) {
        var order = payment.getOrder();
        return new OrderResponse(order.getId(), order.getProductId(), order.getAmountCents(),
            order.getCurrency(), order.getStatus(), payment.getStatus(), payment.getPixCode(), simulationEnabled,
            order.getItems().stream().map(item -> new Item(item.productId(), item.productName(), item.priceCents())).toList());
    }

    public record Item(Long productId, String productName, long priceCents) {
    }
}

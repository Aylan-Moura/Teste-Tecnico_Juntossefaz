package br.com.lojapix.order;

import br.com.lojapix.payment.Payment;
import br.com.lojapix.payment.PaymentStatus;
import java.util.UUID;

public record OrderResponse(
    UUID id, Long productId, long amountCents, String currency, PaymentStatus status,
    PaymentStatus paymentStatus, String pixCode
) {
    static OrderResponse from(Payment payment) {
        var order = payment.getOrder();
        return new OrderResponse(order.getId(), order.getProductId(), order.getAmountCents(),
            order.getCurrency(), order.getStatus(), payment.getStatus(), payment.getPixCode());
    }
}

package br.com.lojapix.gateway;

import br.com.lojapix.payment.PaymentStatus;
import java.util.Optional;
import java.util.UUID;

public interface PaymentGateway {
    Result createPayment(long amountCents, UUID orderId);

    Result simulateAction(String gatewayPaymentId, Action action);

    enum Action {
        APPROVE, DECLINE, CANCEL, EXPIRE
    }

    record Result(String gatewayPaymentId, Optional<PaymentStatus> status, String pixCode) {
    }
}

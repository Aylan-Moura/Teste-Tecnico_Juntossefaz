package br.com.lojapix.gateway;

import br.com.lojapix.payment.PaymentStatus;
import java.util.Optional;
import java.util.UUID;

public class FakePaymentGateway implements PaymentGateway {
    @Override
    public Result createPayment(long amountCents, UUID orderId) {
        String id = "fake_" + orderId;
        return new Result(id, Optional.of(PaymentStatus.PENDING), "SIMULATED_PIX_NOT_PAYABLE_" + id);
    }

    @Override
    public Result simulateAction(String gatewayPaymentId, Action action) {
        var status = switch (action) {
            case APPROVE -> PaymentStatus.PAID;
            case DECLINE -> PaymentStatus.FAILED;
            case CANCEL -> PaymentStatus.CANCELED;
            case EXPIRE -> PaymentStatus.EXPIRED;
        };
        return new Result(gatewayPaymentId, Optional.of(status), null);
    }
}

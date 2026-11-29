package br.com.lojapix.gateway;

import static org.assertj.core.api.Assertions.assertThat;

import br.com.lojapix.payment.PaymentStatus;
import java.util.UUID;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class FakePaymentGatewayTests {
    @ParameterizedTest
    @CsvSource({"APPROVE, PAID", "DECLINE, FAILED", "CANCEL, CANCELED", "EXPIRE, EXPIRED"})
    void simulatesTheCheckoutWithoutNetwork(PaymentGateway.Action action, PaymentStatus expected) {
        PaymentGateway gateway = new FakePaymentGateway();
        var orderId = UUID.randomUUID();
        var created = gateway.createPayment(3990, orderId);
        var simulated = gateway.simulateAction(created.gatewayPaymentId(), action);

        assertThat(created.status()).contains(PaymentStatus.PENDING);
        assertThat(created.pixCode()).startsWith("SIMULATED_PIX_NOT_PAYABLE_");
        assertThat(simulated.gatewayPaymentId()).isEqualTo(created.gatewayPaymentId());
        assertThat(simulated.status()).contains(expected);
    }
}

package br.com.lojapix.gateway;

import static org.assertj.core.api.Assertions.assertThat;

import br.com.lojapix.payment.PaymentStatus;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

class GatewayPaymentStatusMapperTests {
    @ParameterizedTest
    @CsvSource({
        "pending, PENDING", "approved, PAID", "captured, PAID", "confirmed, PAID",
        "declined, FAILED", "failed, FAILED", "cancelled, CANCELED", "expired, EXPIRED",
        "refunded, REFUNDED"
    })
    void mapsDocumentedGatewayStatuses(String gatewayStatus, PaymentStatus expected) {
        assertThat(GatewayPaymentStatusMapper.map(gatewayStatus)).contains(expected);
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"updated", "deleted", "unrecognized", "APPROVED", " "})
    void ignoresStatusesWithoutAnInternalMapping(String gatewayStatus) {
        assertThat(GatewayPaymentStatusMapper.map(gatewayStatus)).isEmpty();
    }
}

package br.com.lojapix.gateway;

import br.com.lojapix.payment.PaymentStatus;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class GatewayPaymentStatusMapper {
    private static final Logger LOG = LoggerFactory.getLogger(GatewayPaymentStatusMapper.class);

    private GatewayPaymentStatusMapper() {
    }

    public static Optional<PaymentStatus> map(String gatewayStatus) {
        return switch (gatewayStatus) {
            case "pending" -> Optional.of(PaymentStatus.PENDING);
            case "approved", "captured", "confirmed" -> Optional.of(PaymentStatus.PAID);
            case "declined", "failed" -> Optional.of(PaymentStatus.FAILED);
            case "cancelled" -> Optional.of(PaymentStatus.CANCELED);
            case "expired" -> Optional.of(PaymentStatus.EXPIRED);
            case "refunded" -> Optional.of(PaymentStatus.REFUNDED);
            case "updated", "deleted" -> Optional.empty();
            case null, default -> {
                LOG.warn("Ignoring unmapped payment status from gateway");
                yield Optional.empty();
            }
        };
    }
}

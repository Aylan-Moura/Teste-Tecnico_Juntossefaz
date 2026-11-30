package br.com.lojapix.order;

import br.com.lojapix.payment.PaymentStatus;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record OrderHistory(List<Entry> orders, boolean hasNext) {
    public record Entry(
        UUID id, String productName, long amountCents, String currency, PaymentStatus status, Instant createdAt,
        int itemCount
    ) {
    }
}

package br.com.lojapix.payment;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public enum PaymentStatus {
    PENDING,
    PAID,
    FAILED,
    CANCELED,
    EXPIRED,
    REFUNDED;

    private static final Logger LOG = LoggerFactory.getLogger(PaymentStatus.class);

    public PaymentStatus transitionTo(PaymentStatus next) {
        boolean allowed = switch (this) {
            case PENDING -> next == PAID || next == FAILED || next == CANCELED || next == EXPIRED;
            case PAID -> next == REFUNDED;
            case FAILED, CANCELED, EXPIRED, REFUNDED -> false;
        };

        if (allowed) {
            return next;
        }

        LOG.debug("Ignoring payment status transition from {} to {}", this, next);
        return this;
    }
}

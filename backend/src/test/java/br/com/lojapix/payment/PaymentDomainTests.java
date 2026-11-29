package br.com.lojapix.payment;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import br.com.lojapix.order.Order;
import br.com.lojapix.product.Product;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class PaymentDomainTests {
    @ParameterizedTest
    @ValueSource(longs = {1, 3990, Long.MAX_VALUE})
    void copiesCatalogPriceInExactCents(long cents) {
        var order = new Order(productWithPrice(cents));
        var payment = new Payment(order, "checkout-test");

        assertThat(order.getAmountCents()).isEqualTo(cents);
        assertThat(payment.getAmountCents()).isEqualTo(cents);
        assertThat(order.getStatus()).isEqualTo(PaymentStatus.PENDING);
        assertThat(payment.getStatus()).isEqualTo(PaymentStatus.PENDING);
    }

    @ParameterizedTest
    @ValueSource(longs = {0, -1, Long.MIN_VALUE})
    void rejectsNonPositiveCatalogPrice(long cents) {
        assertThatIllegalArgumentException().isThrownBy(() -> new Order(productWithPrice(cents)));
    }

    @Test
    void keepsPaidOrderAndPaymentFromReturningToPending() {
        var order = new Order(productWithPrice(3990));
        var payment = new Payment(order, "checkout-test");

        order.transitionTo(PaymentStatus.PAID);
        payment.transitionTo(PaymentStatus.PAID);
        order.transitionTo(PaymentStatus.PENDING);
        payment.transitionTo(PaymentStatus.PENDING);

        assertThat(order.getStatus()).isEqualTo(PaymentStatus.PAID);
        assertThat(payment.getStatus()).isEqualTo(PaymentStatus.PAID);

        order.transitionTo(PaymentStatus.REFUNDED);
        payment.transitionTo(PaymentStatus.REFUNDED);

        assertThat(order.getStatus()).isEqualTo(PaymentStatus.REFUNDED);
        assertThat(payment.getStatus()).isEqualTo(PaymentStatus.REFUNDED);
    }

    private Product productWithPrice(long cents) {
        var product = mock(Product.class);
        when(product.getPriceCents()).thenReturn(cents);
        return product;
    }
}

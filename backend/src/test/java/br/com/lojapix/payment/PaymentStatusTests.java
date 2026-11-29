package br.com.lojapix.payment;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

class PaymentStatusTests {
    @ParameterizedTest
    @MethodSource("statePairs")
    void allowsOnlyDocumentedTransitions(PaymentStatus current, PaymentStatus next, boolean allowed) {
        assertThat(current.transitionTo(next)).isEqualTo(allowed ? next : current);
    }

    @Test
    void ignoresMissingTarget() {
        assertThat(PaymentStatus.PENDING.transitionTo(null)).isEqualTo(PaymentStatus.PENDING);
    }

    private static Stream<Arguments> statePairs() {
        var allowed = Map.of(
            PaymentStatus.PENDING, Set.of(PaymentStatus.PAID, PaymentStatus.FAILED,
                PaymentStatus.EXPIRED, PaymentStatus.CANCELED),
            PaymentStatus.PAID, Set.of(PaymentStatus.REFUNDED)
        );
        var states = Set.of(PaymentStatus.values());
        return states.stream().flatMap(current -> states.stream().map(next ->
            Arguments.of(current, next, allowed.getOrDefault(current, Set.of()).contains(next))));
    }
}

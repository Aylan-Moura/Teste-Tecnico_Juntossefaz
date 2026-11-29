package br.com.lojapix.payment;

import br.com.lojapix.order.Order;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.annotations.UpdateTimestamp;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "payments")
public class Payment {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "order_id", nullable = false)
    private Order order;

    @Column(nullable = false, length = 32)
    private String gateway;

    @Column(length = 128)
    private String gatewayPaymentId;

    @Column(nullable = false, length = 128)
    private String idempotencyKey;

    @Column(length = 64)
    private String checkoutFingerprint;

    @Column(length = 32)
    private String gatewayFailure;


    @Column(nullable = false, length = 16)
    private String method;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private PaymentStatus status;

    @Column(nullable = false)
    private long amountCents;

    @Column(columnDefinition = "text")
    private String pixCode;

    @JdbcTypeCode(SqlTypes.JSON)
    private String rawResponse;

    private Instant expiresAt;

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    @UpdateTimestamp
    @Column(nullable = false)
    private Instant updatedAt;

    protected Payment() {
    }

    public Payment(Order order, String idempotencyKey) {
        this(order, idempotencyKey, null);
    }

    public Payment(Order order, String idempotencyKey, String checkoutFingerprint) {
        this.order = order;
        this.idempotencyKey = idempotencyKey;
        this.checkoutFingerprint = checkoutFingerprint;
        this.gateway = "JUNTOS_SE_FAZ";
        this.method = "pix";
        this.status = PaymentStatus.PENDING;
        this.amountCents = order.getAmountCents();
    }

    public Order getOrder() {
        return order;
    }

    public String getCheckoutFingerprint() {
        return checkoutFingerprint;
    }

    public String getGatewayPaymentId() {
        return gatewayPaymentId;
    }

    public String getGatewayFailure() {
        return gatewayFailure;
    }

    public String getPixCode() {
        return pixCode;
    }

    public void recordGatewayPayment(String gatewayPaymentId, String pixCode) {
        this.gatewayPaymentId = gatewayPaymentId;
        this.pixCode = pixCode;
    }

    public void recordGatewayFailure(String gatewayFailure) {
        this.gatewayFailure = gatewayFailure;
    }

    public UUID getId() {
        return id;
    }

    public long getAmountCents() {
        return amountCents;
    }

    public void transitionTo(PaymentStatus next) {
        status = status.transitionTo(next);
    }

    public PaymentStatus getStatus() {
        return status;
    }
}

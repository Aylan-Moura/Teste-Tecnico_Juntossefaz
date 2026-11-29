package br.com.lojapix.order;

import br.com.lojapix.payment.PaymentStatus;
import br.com.lojapix.product.Product;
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
import org.hibernate.annotations.UpdateTimestamp;

@Entity(name = "StoreOrder")
@Table(name = "orders")
public class Order {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "product_id", nullable = false)
    private Product product;

    @Column(nullable = false)
    private long amountCents;

    @Column(nullable = false, length = 3)
    private String currency;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private PaymentStatus status;

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    @UpdateTimestamp
    @Column(nullable = false)
    private Instant updatedAt;

    protected Order() {
    }

    public Order(Product product) {
        this.product = product;
        long catalogPriceCents = product.getPriceCents();
        if (catalogPriceCents <= 0) {
            throw new IllegalArgumentException("O preço deve ser positivo e expresso em centavos.");
        }
        this.amountCents = catalogPriceCents;
        this.currency = "BRL";
        this.status = PaymentStatus.PENDING;
    }

    public UUID getId() {
        return id;
    }

    public Long getProductId() {
        return product.getId();
    }

    public String getCurrency() {
        return currency;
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

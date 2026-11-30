package br.com.lojapix.order;

import br.com.lojapix.payment.PaymentStatus;
import br.com.lojapix.product.Product;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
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

    @ElementCollection
    @CollectionTable(name = "order_items", joinColumns = @JoinColumn(name = "order_id"))
    @OrderBy("productId")
    private List<OrderItem> items = new ArrayList<>();

    @Column(updatable = false)
    private UUID ownerId;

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
        this(product, null);
    }

    Order(Product product, UUID ownerId) {
        this(List.of(product), ownerId);
    }

    Order(List<Product> products, UUID ownerId) {
        this.product = products.getFirst();
        this.ownerId = ownerId;
        for (var item : products) {
            if (item.getPriceCents() <= 0) {
                throw new IllegalArgumentException("O preço deve ser positivo e expresso em centavos.");
            }
            items.add(OrderItem.from(item));
            amountCents = Math.addExact(amountCents, item.getPriceCents());
        }
        this.currency = "BRL";
        this.status = PaymentStatus.PENDING;
    }

    public UUID getId() {
        return id;
    }

    UUID getOwnerId() {
        return ownerId;
    }

    public Long getProductId() {
        return product.getId();
    }

    List<OrderItem> getItems() {
        return items;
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

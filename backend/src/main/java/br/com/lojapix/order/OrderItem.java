package br.com.lojapix.order;

import br.com.lojapix.product.Product;
import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

@Embeddable
record OrderItem(
    @Column(name = "product_id", nullable = false) Long productId,
    @Column(name = "product_name", nullable = false, length = 120) String productName,
    @Column(name = "price_cents", nullable = false) long priceCents
) {
    static OrderItem from(Product product) {
        return new OrderItem(product.getId(), product.getName(), product.getPriceCents());
    }
}

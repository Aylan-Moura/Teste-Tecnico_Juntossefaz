package br.com.lojapix.order;

import java.util.UUID;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Slice;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface OrderRepository extends JpaRepository<Order, UUID> {
    @Query("""
        select new br.com.lojapix.order.OrderHistory$Entry(
            o.id, p.name, o.amountCents, o.currency, o.status, o.createdAt, size(o.items))
        from StoreOrder o join o.product p
        where o.ownerId = :ownerId
        order by o.createdAt desc, o.id desc
        """)
    Slice<OrderHistory.Entry> history(UUID ownerId, Pageable page);
}

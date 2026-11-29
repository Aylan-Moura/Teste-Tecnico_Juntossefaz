package br.com.lojapix.payment;

import jakarta.persistence.LockModeType;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

public interface PaymentRepository extends JpaRepository<Payment, UUID> {
    Optional<Payment> findByIdempotencyKey(String idempotencyKey);

    Optional<Payment> findByOrderIdAndIdempotencyKey(UUID orderId, String idempotencyKey);

    Optional<Payment> findFirstByOrderIdAndOrderOwnerIdOrderByCreatedAtDescIdDesc(UUID orderId, UUID ownerId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from Payment p where p.order.id = :orderId and p.idempotencyKey = :key")
    Optional<Payment> lockForSimulation(UUID orderId, String key);
}

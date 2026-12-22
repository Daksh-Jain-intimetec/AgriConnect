package com.agriconnect.payment.persistence;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PaymentStatusHistoryJpaRepository extends JpaRepository<PaymentStatusHistoryEntity, Long> {

    List<PaymentStatusHistoryEntity> findByPaymentIdOrderByChangedAtAscIdAsc(Long paymentId);

    Optional<PaymentStatusHistoryEntity> findByPaymentIdAndIdempotencyKey(Long paymentId, String idempotencyKey);
}

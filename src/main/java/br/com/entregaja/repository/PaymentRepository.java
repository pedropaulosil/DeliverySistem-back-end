package br.com.entregaja.repository;

import br.com.entregaja.model.CustomerOrder;
import br.com.entregaja.model.Payment;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface PaymentRepository extends JpaRepository<Payment, Long> {
    Optional<Payment> findByOrder(CustomerOrder order);

    Optional<Payment> findByProviderPaymentId(String providerPaymentId);

    boolean existsByIdempotencyKey(String idempotencyKey);

    java.util.Optional<Payment> findByIdempotencyKey(String idempotencyKey);
}

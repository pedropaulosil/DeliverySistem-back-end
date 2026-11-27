package br.com.entregaja.repository;

import br.com.entregaja.model.CustomerOrder;
import br.com.entregaja.model.Delivery;
import br.com.entregaja.model.DeliveryStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface DeliveryRepository extends JpaRepository<Delivery, Long> {
    Optional<Delivery> findByOrder(CustomerOrder order);

    List<Delivery> findByStatusIn(List<DeliveryStatus> statuses);
}

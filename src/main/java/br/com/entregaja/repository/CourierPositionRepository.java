package br.com.entregaja.repository;

import br.com.entregaja.model.CourierPosition;
import br.com.entregaja.model.Delivery;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface CourierPositionRepository extends JpaRepository<CourierPosition, Long> {
    List<CourierPosition> findByDeliveryOrderByRecordedAtAsc(Delivery delivery);

    CourierPosition findFirstByDeliveryOrderByRecordedAtDesc(Delivery delivery);
}

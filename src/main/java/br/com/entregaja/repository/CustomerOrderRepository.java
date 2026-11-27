package br.com.entregaja.repository;
import br.com.entregaja.model.CustomerOrder;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface CustomerOrderRepository extends JpaRepository<CustomerOrder,Long> {
 List<CustomerOrder> findByCustomerEmailIgnoreCaseOrderByCreatedAtDesc  
(String email);
}

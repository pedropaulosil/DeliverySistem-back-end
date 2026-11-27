package br.com.entregaja.repository;

import br.com.entregaja.model.Product;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface ProductRepository extends JpaRepository<Product, Long> {
    List<Product> findByAvailableTrueAndStoreId(Long storeId);

    List<Product> findByAvailableTrueAndNameContainingIgnoreCase(String name);

    boolean existsByNameAndStoreId(String name, Long storeId);
}

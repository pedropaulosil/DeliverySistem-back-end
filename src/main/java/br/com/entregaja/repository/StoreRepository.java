package br.com.entregaja.repository;

import br.com.entregaja.model.Store;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface StoreRepository extends JpaRepository<Store, Long> {
    List<Store> findByActiveTrueOrderByRatingDesc();

    List<Store> findByActiveTrueAndCategoryIdOrderByRatingDesc(Long categoryId);

    boolean existsByName(String name);

    Optional<Store> findByName(String name);
}

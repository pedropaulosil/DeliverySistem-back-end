package br.com.entregaja.repository;

import br.com.entregaja.model.Promotion;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface PromotionRepository extends JpaRepository<Promotion, Long> {
    List<Promotion> findByActiveTrueOrderBySortOrderAsc();

    boolean existsByTitle(String title);
}

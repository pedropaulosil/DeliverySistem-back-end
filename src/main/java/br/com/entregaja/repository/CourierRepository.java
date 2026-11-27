package br.com.entregaja.repository;

import br.com.entregaja.model.Courier;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface CourierRepository extends JpaRepository<Courier, Long> {
    List<Courier> findByActiveTrueOrderByIdAsc();

    Optional<Courier> findByName(String name);
}

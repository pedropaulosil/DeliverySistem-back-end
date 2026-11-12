package br.com.entregaja.repository;
import br.com.entregaja.model.Category;
import org.springframework.data.jpa.repository.JpaRepository;
public interface CategoryRepository extends JpaRepository<Category,Long> {}

package ru.restaurant.warehouse.repository;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.EntityGraph;
import ru.restaurant.warehouse.entity.StockMovement;
import java.util.List;
public interface StockMovementRepository extends JpaRepository<StockMovement,Long> {
 @EntityGraph(attributePaths="product")
 List<StockMovement> findAllByOrderByCreatedAtDesc();
}
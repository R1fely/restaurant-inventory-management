package ru.restaurant.warehouse.repository;
import org.springframework.data.jpa.repository.JpaRepository;
import ru.restaurant.warehouse.entity.StockMovement;
public interface StockMovementRepository extends JpaRepository<StockMovement,Long> { }
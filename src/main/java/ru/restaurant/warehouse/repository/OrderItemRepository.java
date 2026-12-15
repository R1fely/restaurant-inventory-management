package ru.restaurant.warehouse.repository;
import org.springframework.data.jpa.repository.JpaRepository;
import ru.restaurant.warehouse.entity.OrderItem;
public interface OrderItemRepository extends JpaRepository<OrderItem,Long> { }
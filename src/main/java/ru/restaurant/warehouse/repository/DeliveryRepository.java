package ru.restaurant.warehouse.repository;
import org.springframework.data.jpa.repository.JpaRepository;
import ru.restaurant.warehouse.entity.Delivery;
public interface DeliveryRepository extends JpaRepository<Delivery,Long> { boolean existsByDeliveryNumber(String deliveryNumber); }
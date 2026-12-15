package ru.restaurant.warehouse.repository;
import org.springframework.data.jpa.repository.JpaRepository;
import ru.restaurant.warehouse.entity.CustomerOrder;
public interface CustomerOrderRepository extends JpaRepository<CustomerOrder,Long> { boolean existsByExternalNumber(String externalNumber); }
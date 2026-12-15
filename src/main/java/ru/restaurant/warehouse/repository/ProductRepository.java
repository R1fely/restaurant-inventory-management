package ru.restaurant.warehouse.repository;
import org.springframework.data.jpa.repository.JpaRepository;
import ru.restaurant.warehouse.entity.Product;
public interface ProductRepository extends JpaRepository<Product,Long> { boolean existsByNameIgnoreCase(String name); }
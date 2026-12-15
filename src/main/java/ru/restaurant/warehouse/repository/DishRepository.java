package ru.restaurant.warehouse.repository;
import org.springframework.data.jpa.repository.JpaRepository;
import ru.restaurant.warehouse.entity.Dish;
public interface DishRepository extends JpaRepository<Dish,Long> { boolean existsByNameIgnoreCase(String name); }
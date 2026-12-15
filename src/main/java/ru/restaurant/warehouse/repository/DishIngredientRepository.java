package ru.restaurant.warehouse.repository;
import org.springframework.data.jpa.repository.JpaRepository;
import ru.restaurant.warehouse.entity.DishIngredient;
import java.util.List;
public interface DishIngredientRepository extends JpaRepository<DishIngredient,Long> { List<DishIngredient> findByDishId(Long dishId); }
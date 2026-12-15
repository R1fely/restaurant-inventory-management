package ru.restaurant.warehouse.repository;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import ru.restaurant.warehouse.entity.Dish;
import java.util.*;
public interface DishRepository extends JpaRepository<Dish,Long> {
 boolean existsByNameIgnoreCase(String name);
 @EntityGraph(attributePaths={"ingredients","ingredients.product"})
 @Query("select distinct d from Dish d")
 List<Dish> findAllWithIngredients();
 @EntityGraph(attributePaths={"ingredients","ingredients.product"})
 @Query("select d from Dish d where d.id=:id")
 Optional<Dish> findWithIngredientsById(@Param("id") Long id);
}
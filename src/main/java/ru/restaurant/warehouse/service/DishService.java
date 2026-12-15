package ru.restaurant.warehouse.service;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import ru.restaurant.warehouse.api.ApiDtos.*;
import ru.restaurant.warehouse.entity.*;
import ru.restaurant.warehouse.repository.*;
import java.util.*;
import static org.springframework.http.HttpStatus.*;
@Service
public class DishService {
 private final ProductRepository products; private final DishRepository dishes; private final DishIngredientRepository ingredients;
 public DishService(ProductRepository products,DishRepository dishes,DishIngredientRepository ingredients){this.products=products;this.dishes=dishes;this.ingredients=ingredients;}
 @Transactional public DishResponse create(DishRequest request){
  if(dishes.existsByNameIgnoreCase(request.name())) throw new ResponseStatusException(CONFLICT,"Блюдо с таким названием уже существует");
  Dish dish=dishes.save(new Dish(request.name().trim())); Set<Long> seen=new HashSet<>();
  for(Ingredient item:request.ingredients()){
   if(!seen.add(item.productId())) throw new ResponseStatusException(BAD_REQUEST,"Ингредиент не должен повторяться в рецептуре");
   Product product=products.findById(item.productId()).orElseThrow(()->new ResponseStatusException(NOT_FOUND,"Продукт не найден: "+item.productId()));
   ingredients.save(new DishIngredient(dish,product,item.quantity()));
  }
  return new DishResponse(dish.id,dish.name,request.ingredients().size());
 }
}
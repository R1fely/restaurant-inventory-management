package ru.restaurant.warehouse.service;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import ru.restaurant.warehouse.api.ApiDtos.*;
import ru.restaurant.warehouse.entity.*;
import ru.restaurant.warehouse.repository.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;
import static org.springframework.http.HttpStatus.*;
@Service
public class OrderService {
 private final ProductRepository products; private final StockBatchRepository batches; private final DishRepository dishes;
 private final CustomerOrderRepository orders; private final OrderItemRepository orderItems; private final StockMovementRepository movements;
 public OrderService(ProductRepository products,StockBatchRepository batches,DishRepository dishes,CustomerOrderRepository orders,OrderItemRepository orderItems,StockMovementRepository movements){
  this.products=products;this.batches=batches;this.dishes=dishes;this.orders=orders;this.orderItems=orderItems;this.movements=movements;
 }
 @Transactional public OrderResponse create(OrderRequest request){
  if(orders.existsByExternalNumber(request.externalNumber())) throw new ResponseStatusException(CONFLICT,"Заказ с таким номером уже существует");
  Map<Long,BigDecimal> required=new TreeMap<>(); Map<Long,Dish> selectedDishes=new HashMap<>();
  for(OrderLine line:request.items()){
   Dish dish=dishes.findWithIngredientsById(line.dishId()).orElseThrow(()->new ResponseStatusException(NOT_FOUND,"Блюдо не найдено: "+line.dishId()));
   if(dish.ingredients.isEmpty()) throw new ResponseStatusException(BAD_REQUEST,"У блюда отсутствует рецептура: "+dish.name);
   selectedDishes.put(dish.id,dish);
   for(DishIngredient ingredient:dish.ingredients) required.merge(ingredient.product.id,ingredient.quantity.multiply(BigDecimal.valueOf(line.quantity())),BigDecimal::add);
  }
  Map<Long,List<StockBatch>> locked=new LinkedHashMap<>();
  for(Long productId:required.keySet()) locked.put(productId,batches.findAvailableForUpdate(productId,LocalDate.now()));
  for(var entry:required.entrySet()){
   BigDecimal available=locked.get(entry.getKey()).stream().map(batch->batch.quantity).reduce(BigDecimal.ZERO,BigDecimal::add);
   if(available.compareTo(entry.getValue())<0){
    Product product=products.findById(entry.getKey()).orElseThrow();
    throw new ResponseStatusException(CONFLICT,"Недостаточно продукта '"+product.name+"': нужно "+entry.getValue()+", доступно "+available);
   }
  }
  CustomerOrder order=orders.saveAndFlush(new CustomerOrder(request.externalNumber(),"CREATED"));
  for(OrderLine line:request.items()) orderItems.save(new OrderItem(order,selectedDishes.get(line.dishId()),line.quantity()));
  for(var entry:required.entrySet()){
   BigDecimal left=entry.getValue();
   for(StockBatch batch:locked.get(entry.getKey())){
    if(left.signum()<=0) break;
    BigDecimal used=batch.quantity.min(left); batch.quantity=batch.quantity.subtract(used); left=left.subtract(used);
   }
   Product product=products.findById(entry.getKey()).orElseThrow();
   movements.save(new StockMovement(product,entry.getValue().negate(),"OUT",request.externalNumber()));
  }
  return new OrderResponse(order.id,order.externalNumber,order.status,"Заказ оформлен, списание выполнено по FEFO");
 }
}
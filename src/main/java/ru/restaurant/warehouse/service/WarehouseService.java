package ru.restaurant.warehouse.service;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import ru.restaurant.warehouse.api.ApiDtos.*;
import ru.restaurant.warehouse.entity.*;
import ru.restaurant.warehouse.repository.*;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;
import java.util.stream.Collectors;
import static org.springframework.http.HttpStatus.*;
@Service
public class WarehouseService {
 private final ProductRepository products; private final DeliveryRepository deliveries;
 private final StockBatchRepository batches; private final DishRepository dishes;
 private final DishIngredientRepository ingredients; private final CustomerOrderRepository orders;
 private final OrderItemRepository orderItems; private final StockMovementRepository movements;
 public WarehouseService(ProductRepository products,DeliveryRepository deliveries,StockBatchRepository batches,DishRepository dishes,
  DishIngredientRepository ingredients,CustomerOrderRepository orders,OrderItemRepository orderItems,StockMovementRepository movements){
  this.products=products;this.deliveries=deliveries;this.batches=batches;this.dishes=dishes;this.ingredients=ingredients;
  this.orders=orders;this.orderItems=orderItems;this.movements=movements;
 }
 @Transactional public ProductResponse createProduct(ProductRequest r){
  if(products.existsByNameIgnoreCase(r.name())) throw new ResponseStatusException(CONFLICT,"Продукт с таким названием уже существует");
  Product p=products.save(new Product(r.name().trim(),r.unit().trim(),r.shelfLifeDays()));
  return productResponse(p);
 }
 @Transactional(readOnly=true) public List<ProductResponse> products(){return products.findAll().stream().sorted(Comparator.comparing(p->p.name)).map(this::productResponse).toList();}
 @Transactional public DeliveryResponse createDelivery(DeliveryRequest r){
  if(deliveries.existsByDeliveryNumber(r.deliveryNumber())) throw new ResponseStatusException(CONFLICT,"Поставка с таким номером уже существует");
  Delivery d=deliveries.save(new Delivery(r.deliveryNumber(),r.receivedAt()));
  for(DeliveryItem item:r.items()){
   Product p=products.findById(item.productId()).orElseThrow(()->new ResponseStatusException(NOT_FOUND,"Продукт не найден: "+item.productId()));
   LocalDate expiry=item.expiresAt()==null?r.receivedAt().plusDays(p.shelfLifeDays):item.expiresAt();
   if(expiry.isBefore(r.receivedAt())) throw new ResponseStatusException(BAD_REQUEST,"Срок годности раньше даты поставки");
   batches.save(new StockBatch(d,p,item.quantity(),r.receivedAt(),expiry));
   movements.save(new StockMovement(p,item.quantity(),"IN",r.deliveryNumber()));
  }
  return new DeliveryResponse(d.id,r.deliveryNumber(),r.items().size());
 }
 @Transactional public DishResponse createDish(DishRequest r){
  if(dishes.existsByNameIgnoreCase(r.name())) throw new ResponseStatusException(CONFLICT,"Блюдо с таким названием уже существует");
  Dish dish=dishes.save(new Dish(r.name().trim()));
  Set<Long> seen=new HashSet<>();
  for(Ingredient item:r.ingredients()){
   if(!seen.add(item.productId())) throw new ResponseStatusException(BAD_REQUEST,"Ингредиент не должен повторяться в рецептуре");
   Product p=products.findById(item.productId()).orElseThrow(()->new ResponseStatusException(NOT_FOUND,"Продукт не найден: "+item.productId()));
   ingredients.save(new DishIngredient(dish,p,item.quantity()));
  }
  return new DishResponse(dish.id,dish.name,r.ingredients().size());
 }
 @Transactional(readOnly=true) public List<StockRow> stock(){
  LocalDate today=LocalDate.now();
  return products.findAll().stream().sorted(Comparator.comparing(p->p.name)).map(p->{
   List<StockBatch> list=batches.findAll().stream().filter(b->b.product.id.equals(p.id)&&!b.expiresAt.isBefore(today)&&b.quantity.signum()>0).toList();
   BigDecimal qty=list.stream().map(b->b.quantity).reduce(BigDecimal.ZERO,BigDecimal::add);
   LocalDate expiry=list.stream().map(b->b.expiresAt).min(LocalDate::compareTo).orElse(null);
   return new StockRow(p.id,p.name,p.unit,qty,expiry);
  }).toList();
 }
 @Transactional(readOnly=true) public List<ExpiringBatch> expiring(int withinDays){
  if(withinDays<0||withinDays>365) throw new ResponseStatusException(BAD_REQUEST,"withinDays должен быть от 0 до 365");
  LocalDate today=LocalDate.now();
  return batches.findAll().stream().filter(b->b.quantity.signum()>0&&!b.expiresAt.isBefore(today)&&!b.expiresAt.isAfter(today.plusDays(withinDays)))
   .sorted(Comparator.comparing(b->b.expiresAt)).map(b->new ExpiringBatch(b.id,b.product.name,b.quantity,b.expiresAt,java.time.temporal.ChronoUnit.DAYS.between(today,b.expiresAt))).toList();
 }
 @Transactional(readOnly=true) public List<StopListRow> stopList(){
  Map<Long,BigDecimal> stock=availableStock();
  return dishes.findAll().stream().filter(d->!d.ingredients.isEmpty()).map(d->{
   List<String> missing=d.ingredients.stream().filter(i->stock.getOrDefault(i.product.id,BigDecimal.ZERO).compareTo(i.quantity)<0)
    .map(i->i.product.name+" (нужно "+i.quantity+", доступно "+stock.getOrDefault(i.product.id,BigDecimal.ZERO)+")").toList();
   return missing.isEmpty()?null:new StopListRow(d.id,d.name,String.join(", ",missing));
  }).filter(Objects::nonNull).sorted(Comparator.comparing(StopListRow::dishName)).toList();
 }
 @Transactional public OrderResponse createOrder(OrderRequest r){
  if(orders.existsByExternalNumber(r.externalNumber())) throw new ResponseStatusException(CONFLICT,"Заказ с таким номером уже существует");
  Map<Long,BigDecimal> required=new TreeMap<>(); Map<Long,Dish> selectedDishes=new HashMap<>();
  for(OrderLine line:r.items()){
   Dish dish=dishes.findById(line.dishId()).orElseThrow(()->new ResponseStatusException(NOT_FOUND,"Блюдо не найдено: "+line.dishId()));
   if(dish.ingredients.isEmpty()) throw new ResponseStatusException(BAD_REQUEST,"У блюда отсутствует рецептура: "+dish.name);
   selectedDishes.put(dish.id,dish);
   for(DishIngredient ingredient:dish.ingredients) required.merge(ingredient.product.id,ingredient.quantity.multiply(BigDecimal.valueOf(line.quantity())),BigDecimal::add);
  }
  Map<Long,List<StockBatch>> locked=new LinkedHashMap<>();
  for(Long productId:required.keySet()) locked.put(productId,batches.findAvailableForUpdate(productId,LocalDate.now()));
  for(var entry:required.entrySet()){
   BigDecimal available=locked.get(entry.getKey()).stream().map(b->b.quantity).reduce(BigDecimal.ZERO,BigDecimal::add);
   if(available.compareTo(entry.getValue())<0){
    Product p=products.findById(entry.getKey()).orElseThrow();
    throw new ResponseStatusException(CONFLICT,"Недостаточно продукта '"+p.name+"': нужно "+entry.getValue()+", доступно "+available);
   }
  }
  CustomerOrder order=orders.saveAndFlush(new CustomerOrder(r.externalNumber(),"CREATED"));
  for(OrderLine line:r.items()) orderItems.save(new OrderItem(order,selectedDishes.get(line.dishId()),line.quantity()));
  for(var entry:required.entrySet()){
   BigDecimal left=entry.getValue();
   for(StockBatch batch:locked.get(entry.getKey())){
    if(left.signum()<=0) break;
    BigDecimal used=batch.quantity.min(left); batch.quantity=batch.quantity.subtract(used); left=left.subtract(used);
   }
   Product product=products.findById(entry.getKey()).orElseThrow();
   movements.save(new StockMovement(product,entry.getValue().negate(),"OUT",r.externalNumber()));
  }
  return new OrderResponse(order.id,order.externalNumber,order.status,"Заказ оформлен, списание выполнено по FEFO");
 }
 @Transactional(readOnly=true) public List<HotOffer> hotOffers(){
  Map<Long,BigDecimal> stock=availableStock(); LocalDate today=LocalDate.now(); List<HotOffer> result=new ArrayList<>();
  for(Dish dish:dishes.findAll()){
   if(dish.ingredients.isEmpty()) continue;
   boolean canPrepare=dish.ingredients.stream().allMatch(i->stock.getOrDefault(i.product.id,BigDecimal.ZERO).compareTo(i.quantity)>=0);
   if(!canPrepare) continue;
   List<StockBatch> soon=batches.findAll().stream().filter(b->b.quantity.signum()>0&&!b.expiresAt.isBefore(today)&&!b.expiresAt.isAfter(today.plusDays(7)))
    .filter(b->dish.ingredients.stream().anyMatch(i->i.product.id.equals(b.product.id))).toList();
   if(!soon.isEmpty()){
    int priority=soon.stream().mapToInt(b->(int)(7-Math.min(7,java.time.temporal.ChronoUnit.DAYS.between(today,b.expiresAt)))).max().orElse(0);
    String reason=soon.stream().map(b->b.product.name+" истекает "+b.expiresAt).distinct().collect(Collectors.joining("; "));
    result.add(new HotOffer(dish.id,dish.name,priority,reason));
   }
  }
  return result.stream().sorted(Comparator.comparingInt(HotOffer::priority).reversed().thenComparing(HotOffer::dishName)).toList();
 }
 @Transactional(readOnly=true) public List<MovementRow> movements(){
  return movements.findAll().stream().map(m->new MovementRow(m.id,m.product.id,m.product.name,m.quantity,m.movementType,m.reference,m.createdAt)).toList();
 }
 private Map<Long,BigDecimal> availableStock(){
  LocalDate today=LocalDate.now(); Map<Long,BigDecimal> result=new HashMap<>();
  for(StockBatch b:batches.findAll()) if(b.quantity.signum()>0&&!b.expiresAt.isBefore(today)) result.merge(b.product.id,b.quantity,BigDecimal::add);
  return result;
 }
 private ProductResponse productResponse(Product p){return new ProductResponse(p.id,p.name,p.unit,p.shelfLifeDays);}
}
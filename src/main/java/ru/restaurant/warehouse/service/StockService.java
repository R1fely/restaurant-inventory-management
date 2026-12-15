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
import java.util.stream.Collectors;
import static org.springframework.http.HttpStatus.BAD_REQUEST;
@Service
public class StockService {
 private final ProductRepository products; private final StockBatchRepository batches; private final DishRepository dishes; private final StockMovementRepository movements;
 public StockService(ProductRepository products,StockBatchRepository batches,DishRepository dishes,StockMovementRepository movements){
  this.products=products;this.batches=batches;this.dishes=dishes;this.movements=movements;
 }
 @Transactional(readOnly=true) public List<StockRow> stock(){
  LocalDate today=LocalDate.now();
  Map<Long,List<StockBatch>> grouped=batches.findAllAvailable(today).stream().collect(Collectors.groupingBy(b->b.product.id));
  return products.findAll().stream().sorted(Comparator.comparing(p->p.name)).map(p->{
   List<StockBatch> list=grouped.getOrDefault(p.id,List.of());
   BigDecimal quantity=list.stream().map(b->b.quantity).reduce(BigDecimal.ZERO,BigDecimal::add);
   LocalDate nearest=list.stream().map(b->b.expiresAt).min(LocalDate::compareTo).orElse(null);
   return new StockRow(p.id,p.name,p.unit,quantity,nearest);
  }).toList();
 }
 @Transactional(readOnly=true) public List<ExpiringBatch> expiring(int withinDays){
  if(withinDays<0||withinDays>365) throw new ResponseStatusException(BAD_REQUEST,"withinDays должен быть от 0 до 365");
  LocalDate today=LocalDate.now();
  return batches.findExpiring(today,today.plusDays(withinDays)).stream()
   .map(b->new ExpiringBatch(b.id,b.product.name,b.quantity,b.expiresAt,java.time.temporal.ChronoUnit.DAYS.between(today,b.expiresAt))).toList();
 }
 @Transactional(readOnly=true) public List<StopListRow> stopList(){
  Map<Long,BigDecimal> stock=availableStock();
  return dishes.findAllWithIngredients().stream().filter(d->!d.ingredients.isEmpty()).map(d->{
   List<String> missing=d.ingredients.stream().filter(i->stock.getOrDefault(i.product.id,BigDecimal.ZERO).compareTo(i.quantity)<0)
    .map(i->i.product.name+" (нужно "+i.quantity+", доступно "+stock.getOrDefault(i.product.id,BigDecimal.ZERO)+")").toList();
   return missing.isEmpty()?null:new StopListRow(d.id,d.name,String.join(", ",missing));
  }).filter(Objects::nonNull).sorted(Comparator.comparing(StopListRow::dishName)).toList();
 }
 @Transactional(readOnly=true) public List<HotOffer> hotOffers(){
  Map<Long,BigDecimal> stock=availableStock(); LocalDate today=LocalDate.now(); List<HotOffer> result=new ArrayList<>();
  List<StockBatch> expiring=batches.findExpiring(today,today.plusDays(7));
  for(Dish dish:dishes.findAllWithIngredients()){
   if(dish.ingredients.isEmpty()) continue;
   boolean canPrepare=dish.ingredients.stream().allMatch(i->stock.getOrDefault(i.product.id,BigDecimal.ZERO).compareTo(i.quantity)>=0);
   if(!canPrepare) continue;
   List<StockBatch> soon=expiring.stream().filter(b->dish.ingredients.stream().anyMatch(i->i.product.id.equals(b.product.id))).toList();
   if(!soon.isEmpty()){
    int priority=soon.stream().mapToInt(b->(int)(7-Math.min(7,java.time.temporal.ChronoUnit.DAYS.between(today,b.expiresAt)))).max().orElse(0);
    String reason=soon.stream().map(b->b.product.name+" истекает "+b.expiresAt).distinct().collect(Collectors.joining("; "));
    result.add(new HotOffer(dish.id,dish.name,priority,reason));
   }
  }
  return result.stream().sorted(Comparator.comparingInt(HotOffer::priority).reversed().thenComparing(HotOffer::dishName)).toList();
 }
 @Transactional(readOnly=true) public List<MovementRow> movements(){
  return movements.findAllByOrderByCreatedAtDesc().stream().map(m->new MovementRow(m.id,m.product.id,m.product.name,m.quantity,m.movementType,m.reference,m.createdAt)).toList();
 }
 private Map<Long,BigDecimal> availableStock(){
  Map<Long,BigDecimal> result=new HashMap<>();
  for(StockBatch batch:batches.findAllAvailable(LocalDate.now())) result.merge(batch.product.id,batch.quantity,BigDecimal::add);
  return result;
 }
}
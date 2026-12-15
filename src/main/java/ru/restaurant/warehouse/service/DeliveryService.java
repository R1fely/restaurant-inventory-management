package ru.restaurant.warehouse.service;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import ru.restaurant.warehouse.api.ApiDtos.*;
import ru.restaurant.warehouse.entity.*;
import ru.restaurant.warehouse.repository.*;
import java.time.LocalDate;
import static org.springframework.http.HttpStatus.*;
@Service
public class DeliveryService {
 private final ProductRepository products; private final DeliveryRepository deliveries;
 private final StockBatchRepository batches; private final StockMovementRepository movements;
 public DeliveryService(ProductRepository products,DeliveryRepository deliveries,StockBatchRepository batches,StockMovementRepository movements){
  this.products=products;this.deliveries=deliveries;this.batches=batches;this.movements=movements;
 }
 @Transactional public DeliveryResponse receive(DeliveryRequest request){
  if(deliveries.existsByDeliveryNumber(request.deliveryNumber())) throw new ResponseStatusException(CONFLICT,"Поставка с таким номером уже существует");
  Delivery delivery=deliveries.save(new Delivery(request.deliveryNumber(),request.receivedAt()));
  for(DeliveryItem item:request.items()){
   Product product=products.findById(item.productId()).orElseThrow(()->new ResponseStatusException(NOT_FOUND,"Продукт не найден: "+item.productId()));
   LocalDate expiry=item.expiresAt()==null?request.receivedAt().plusDays(product.shelfLifeDays):item.expiresAt();
   if(expiry.isBefore(request.receivedAt())) throw new ResponseStatusException(BAD_REQUEST,"Срок годности раньше даты поставки");
   batches.save(new StockBatch(delivery,product,item.quantity(),request.receivedAt(),expiry));
   movements.save(new StockMovement(product,item.quantity(),"IN",request.deliveryNumber()));
  }
  return new DeliveryResponse(delivery.id,request.deliveryNumber(),request.items().size());
 }
}
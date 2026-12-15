package ru.restaurant.warehouse.controller;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import ru.restaurant.warehouse.api.ApiDtos.*;
import ru.restaurant.warehouse.service.WarehouseService;
@RestController @RequestMapping("/api/deliveries")
public class DeliveryController {
 private final WarehouseService service;
 public DeliveryController(WarehouseService service){this.service=service;}
 @PostMapping @ResponseStatus(HttpStatus.CREATED) public DeliveryResponse create(@Valid @RequestBody DeliveryRequest request){return service.createDelivery(request);}
}
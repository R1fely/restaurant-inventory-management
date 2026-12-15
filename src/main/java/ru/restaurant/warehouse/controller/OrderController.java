package ru.restaurant.warehouse.controller;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import ru.restaurant.warehouse.api.ApiDtos.*;
import ru.restaurant.warehouse.service.OrderService;
@RestController @RequestMapping("/api/orders")
public class OrderController {
 private final OrderService service;
 public OrderController(OrderService service){this.service=service;}
 @PostMapping @ResponseStatus(HttpStatus.CREATED) public OrderResponse create(@Valid @RequestBody OrderRequest request){return service.create(request);}
}
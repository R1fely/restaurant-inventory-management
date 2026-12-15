package ru.restaurant.warehouse.controller;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import ru.restaurant.warehouse.api.ApiDtos.*;
import ru.restaurant.warehouse.service.WarehouseService;
@RestController @RequestMapping("/api/dishes")
public class DishController {
 private final WarehouseService service;
 public DishController(WarehouseService service){this.service=service;}
 @PostMapping @ResponseStatus(HttpStatus.CREATED) public DishResponse create(@Valid @RequestBody DishRequest request){return service.createDish(request);}
}